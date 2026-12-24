package com.yuukifst.orpheus.data.worker

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.OneTimeWorkRequest
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.yuukifst.orpheus.data.preferences.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import com.yuukifst.orpheus.data.observer.MediaStoreObserver
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import timber.log.Timber
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

data class SyncProgress(
    val isRunning: Boolean = false,
    val currentCount: Int = 0,
    val totalCount: Int = 0,
    val isCompleted: Boolean = false,
    val phase: SyncPhase = SyncPhase.IDLE
) {
    enum class SyncPhase {
        IDLE,
        FETCHING_MEDIASTORE,
        PROCESSING_FILES,
        SAVING_TO_DATABASE,
        SCANNING_LRC,
        CLEANING_CACHE,
        SYNCING_CLOUD,
        COMPLETING
    }

    val progress: Float
        get() = if (totalCount > 0) currentCount.toFloat() / totalCount else 0f

    val hasProgress: Boolean
        get() = totalCount > 0
    }

@Singleton
class SyncManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val mediaStoreObserver: MediaStoreObserver
) {
    // Lazy and first touched off the main thread: WorkManager init must stay out of the first composition.
    private val workManager by lazy { WorkManager.getInstance(context) }
    private val sharingScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var mediaStoreAutoSyncJob: Job? = null
    private val autoSyncLock = Any()
    @Volatile
    private var lastForegroundSyncTime = 0L
    @Volatile
    private var currentSyncWorkId: UUID? = null

    val isSyncing: Flow<Boolean> =
        workInfosForSyncWork()
            .map { workInfos ->
                val isRunning = workInfos.any { it.state == WorkInfo.State.RUNNING }
                val isFreshlyEnqueued = workInfos.any {
                    it.state == WorkInfo.State.ENQUEUED && it.runAttemptCount == 0
                }
                isRunning || isFreshlyEnqueued
            }
            .distinctUntilChanged()
            .shareIn(
                scope = sharingScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
                replay = 1
            )

    val syncFailed: Flow<Unit> =
        workInfosForSyncWork()
            .map { workInfos ->
                latestForegroundSyncWork(workInfos)?.state == WorkInfo.State.FAILED
            }
            .distinctUntilChanged()
            .filter { it }
            .map { }
            .shareIn(
                scope = sharingScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
                replay = 0
            )

    private fun workInfosForSyncWork(): Flow<List<WorkInfo>> =
        flow { emitAll(workManager.getWorkInfosForUniqueWorkFlow(SyncWorker.WORK_NAME)) }

    private val started = AtomicBoolean(false)

    fun start() {
        if (!started.compareAndSet(false, true)) return
        observeStorageChanges()
        observeAppForeground()
        sharingScope.launch { schedulePeriodicMaintenance() }
    }

    private fun schedulePeriodicMaintenance() {
        workManager.enqueueUniquePeriodicWork(
            SyncWorker.PERIODIC_MAINTENANCE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            SyncWorker.periodicMaintenanceWork()
        )
    }

    val syncProgress: Flow<SyncProgress> =
        workInfosForSyncWork()
            .map { workInfos ->
                val runningWork = workInfos.firstOrNull { it.state == WorkInfo.State.RUNNING }
                val succeededWork = workInfos.firstOrNull { it.state == WorkInfo.State.SUCCEEDED }
                val enqueuedWork = workInfos.firstOrNull { it.state == WorkInfo.State.ENQUEUED }

                when {
                    runningWork != null -> {
                        val current = runningWork.progress.getInt(SyncWorker.PROGRESS_CURRENT, 0)
                        val total = runningWork.progress.getInt(SyncWorker.PROGRESS_TOTAL, 0)
                        val phaseOrdinal = runningWork.progress.getInt(SyncWorker.PROGRESS_PHASE, 0)
                        val phase = try {
                            SyncProgress.SyncPhase.entries[phaseOrdinal]
                        } catch (e: IndexOutOfBoundsException) {
                            SyncProgress.SyncPhase.IDLE
                        }
                        SyncProgress(
                            isRunning = true,
                            currentCount = current,
                            totalCount = total,
                            isCompleted = false,
                            phase = phase
                        )
                    }
                    succeededWork != null -> {
                        val total = readCompletedSongCount(succeededWork)
                        SyncProgress(
                            isRunning = false,
                            currentCount = total,
                            totalCount = total,
                            isCompleted = true,
                            phase = SyncProgress.SyncPhase.COMPLETING
                        )
                    }
                    enqueuedWork != null -> {
                        if (enqueuedWork.runAttemptCount == 0) {
                            SyncProgress(isRunning = true, isCompleted = false, phase = SyncProgress.SyncPhase.IDLE)
                        } else {
                            SyncProgress()
                        }
                    }
                    else -> SyncProgress()
                }
            }
            .distinctUntilChanged()
            .shareIn(
                scope = sharingScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
                replay = 1
            )

    val isFetchingChanges: Flow<Boolean> = syncProgress
        .map { progress ->
            progress.isRunning && progress.phase in CHANGE_PHASES
        }
        .distinctUntilChanged()
        .shareIn(
            scope = sharingScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            replay = 1
        )

    fun sync() {
        sharingScope.launch {
            val now = System.currentTimeMillis()
            val lastSyncTimestamp = userPreferencesRepository.getLastSyncTimestamp()
            val shouldRunSync =
                lastSyncTimestamp <= 0L || (now - lastSyncTimestamp) >= MIN_SYNC_INTERVAL_MS

            if (!shouldRunSync) {
                val ageSeconds = (now - lastSyncTimestamp) / 1000
                Timber.tag(TAG).d("Skipping startup sync (last sync ${ageSeconds}s ago)")
                return@launch
            }

            Timber.tag(TAG).i("Startup sync requested - Scheduling Incremental Sync")
            enqueueSyncWork(
                request = SyncWorker.incrementalSyncWork(),
                policy = ExistingWorkPolicy.KEEP,
            )
        }
    }

    fun incrementalSync() {
        Timber.tag(TAG).i("Incremental sync requested - Scheduling incremental worker")
        enqueueSyncWork(
            request = SyncWorker.incrementalSyncWork(runMaintenance = false),
            policy = ExistingWorkPolicy.REPLACE
        )
    }

    fun fullSync(deepScan: Boolean = true) {
        Timber.tag(TAG).i("Full sync requested - Scheduling full sync worker")
        enqueueSyncWork(
            request = SyncWorker.fullSyncWork(deepScan = deepScan),
            policy = ExistingWorkPolicy.REPLACE
        )
    }

    fun rebuildDatabase() {
        Timber.tag(TAG).i("Rebuild database requested - Scheduling rebuild worker")
        enqueueSyncWork(
            request = SyncWorker.rebuildDatabaseWork(),
            policy = ExistingWorkPolicy.REPLACE
        )
    }

    fun forceRefresh() {
        Timber.tag(TAG).i("Manual local refresh requested - Scheduling incremental worker")
        enqueueSyncWork(
            request = SyncWorker.incrementalSyncWork(runMaintenance = false),
            policy = ExistingWorkPolicy.REPLACE
        )
    }

    private fun readCompletedSongCount(workInfo: WorkInfo): Int {
        val intValue = workInfo.outputData.getInt(SyncWorker.OUTPUT_TOTAL_SONGS, -1)
        if (intValue >= 0) return intValue

        return workInfo.outputData
            .getLong(SyncWorker.OUTPUT_TOTAL_SONGS, 0L)
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
    }

    private fun latestForegroundSyncWork(workInfos: List<WorkInfo>): WorkInfo? {
        val activeWork = workInfos.firstOrNull {
            it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED
        }
        if (activeWork != null) {
            currentSyncWorkId = activeWork.id
            return activeWork
        }

        return currentSyncWorkId?.let { id ->
            workInfos.firstOrNull { it.id == id }
        }
    }

    private fun observeStorageChanges() {
        sharingScope.launch {
            mediaStoreObserver.externalMediaStoreChanges.collect {
                scheduleLocalAutoSync()
            }
        }
    }

    private fun scheduleLocalAutoSync() {
        synchronized(autoSyncLock) {
            mediaStoreAutoSyncJob?.cancel()
            mediaStoreAutoSyncJob = sharingScope.launch {
                runLocalAutoSyncAfterDebounce()
            }
        }
    }

    private suspend fun runLocalAutoSyncAfterDebounce() {
        delay(MEDIASTORE_CHANGE_DEBOUNCE_MS)
        if (!userPreferencesRepository.initialSetupDoneFlow.first()) {
            Timber.tag(TAG).d("Skipping storage-change sync: initial setup not finished")
            return
        }
        Timber.tag(TAG).i("Storage change detected - scheduling local incremental sync")
        enqueueSyncWork(
            request = SyncWorker.incrementalSyncWork(runMaintenance = false),
            policy = ExistingWorkPolicy.KEEP,
        )
    }

    private fun observeAppForeground() {
        val registerObserver = {
            ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    maybeRunForegroundCatchUpSync()
                }
            })
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            registerObserver()
        } else {
            Handler(Looper.getMainLooper()).post(registerObserver)
        }
    }

    private fun maybeRunForegroundCatchUpSync() {
        val now = System.currentTimeMillis()
        if (now - lastForegroundSyncTime < FOREGROUND_SYNC_COOLDOWN_MS) {
            Timber.tag(TAG).d("Skipping foreground catch-up sync (cooldown active)")
            return
        }
        sharingScope.launch {
            if (!userPreferencesRepository.initialSetupDoneFlow.first()) {
                Timber.tag(TAG).d("Skipping foreground catch-up sync: initial setup not finished")
                return@launch
            }
            val lastSync = userPreferencesRepository.getLastSyncTimestamp()
            if (!shouldEnqueueForegroundCatchUp(now, lastForegroundSyncTime, lastSync)) {
                lastForegroundSyncTime = now
                val ageSeconds = (now - lastSync) / 1000
                Timber.tag(TAG).d("Skipping foreground catch-up (last sync ${ageSeconds}s ago)")
                return@launch
            }
            lastForegroundSyncTime = now
            Timber.tag(TAG).i("Foreground catch-up - scheduling local incremental sync")
            enqueueSyncWork(
                request = SyncWorker.incrementalSyncWork(runMaintenance = false),
                policy = ExistingWorkPolicy.KEEP,
            )
        }
    }

    private fun enqueueSyncWork(
        request: OneTimeWorkRequest,
        policy: ExistingWorkPolicy,
    ) {
        currentSyncWorkId = request.id
        workManager.enqueueUniqueWork(
            SyncWorker.WORK_NAME,
            policy,
            request
        )
    }

    companion object {
        private const val TAG = "SyncManager"
        private const val MEDIASTORE_CHANGE_DEBOUNCE_MS = 1_500L

        private val CHANGE_PHASES = setOf(
            SyncProgress.SyncPhase.IDLE,
            SyncProgress.SyncPhase.FETCHING_MEDIASTORE,
            SyncProgress.SyncPhase.PROCESSING_FILES,
            SyncProgress.SyncPhase.SAVING_TO_DATABASE
        )
    }
}
