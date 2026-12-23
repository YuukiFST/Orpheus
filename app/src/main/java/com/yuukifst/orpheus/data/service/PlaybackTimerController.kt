package com.yuukifst.orpheus.data.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import timber.log.Timber

interface SleepTimerAlarmScheduler {
    fun schedule(triggerAtMillis: Long)
    fun cancel()
}

class AlarmManagerSleepTimerScheduler(private val context: Context) : SleepTimerAlarmScheduler {
    private val alarmManager by lazy {
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    }

    private fun createPendingIntent(): PendingIntent {
        val intent = Intent(context, SleepTimerReceiver::class.java).apply {
            action = MusicService.ACTION_SLEEP_TIMER_EXPIRED
            setPackage(context.packageName)
        }
        return PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    override fun schedule(triggerAtMillis: Long) {
        val pendingIntent = createPendingIntent()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent,
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent,
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            }
        } catch (e: SecurityException) {
            Timber.tag(TAG).w(e, "Exact alarm denied; using inexact sleep timer")
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    override fun cancel() {
        alarmManager.cancel(createPendingIntent())
    }

    private companion object {
        const val TAG = "SleepTimerScheduler"
    }
}

class PlaybackTimerController(
    private val playerProvider: () -> Player,
    private val alarmScheduler: SleepTimerAlarmScheduler,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private var endOfTrackTimerSongId: String? = null

    private var countedPlayActive = false
    private var countedPlayTarget = 0
    private var countedPlayCount = 0
    private var countedOriginalId: String? = null
    private var countedPlayListener: Player.Listener? = null

    fun setDurationSleepTimer(minutes: Int) {
        if (minutes <= 0) {
            cancelSleepTimers()
            return
        }
        endOfTrackTimerSongId = null
        alarmScheduler.schedule(clock() + (minutes * 60_000L))
        Timber.tag(TAG).d("Sleep timer set for %d minutes", minutes)
    }

    fun setEndOfTrackSleepTimer(enabled: Boolean) {
        if (!enabled) {
            endOfTrackTimerSongId = null
            Timber.tag(TAG).d("End-of-track timer disabled")
            return
        }
        alarmScheduler.cancel()
        val currentSongId = playerProvider().currentMediaItem?.mediaId
        if (currentSongId.isNullOrBlank()) {
            endOfTrackTimerSongId = null
            Timber.tag(TAG).d("End-of-track timer ignored: no active song")
            return
        }
        endOfTrackTimerSongId = currentSongId
        Timber.tag(TAG).d("End-of-track timer set for mediaId=%s", currentSongId)
    }

    fun cancelSleepTimers() {
        alarmScheduler.cancel()
        endOfTrackTimerSongId = null
        Timber.tag(TAG).d("Sleep timers cancelled")
    }

    fun onDurationSleepTimerExpired() {
        alarmScheduler.cancel()
        playerProvider().pause()
    }

    fun clearEndOfTrackTimer() {
        endOfTrackTimerSongId = null
    }

    fun handleMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val eotTargetSongId = endOfTrackTimerSongId
        if (eotTargetSongId.isNullOrBlank()) return

        val player = playerProvider()
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
            val previousSongId = player.run {
                if (previousMediaItemIndex != C.INDEX_UNSET) {
                    runCatching { getMediaItemAt(previousMediaItemIndex).mediaId }.getOrNull()
                } else {
                    null
                }
            }
            if (previousSongId == eotTargetSongId) {
                endOfTrackTimerSongId = null
                player.seekTo(0L)
                player.pause()
                Timber.tag(TAG).d("Paused playback at end of track timer")
            }
        } else if (mediaItem?.mediaId != eotTargetSongId) {
            endOfTrackTimerSongId = null
            Timber.tag(TAG).d("Cleared end-of-track timer after manual track change")
        }
    }

    fun startCountedPlay(count: Int) {
        val player = playerProvider()
        val currentItem = player.currentMediaItem ?: return

        stopCountedPlay()

        countedPlayTarget = count
        countedPlayCount = 1
        countedOriginalId = currentItem.mediaId
        countedPlayActive = true

        player.repeatMode = Player.REPEAT_MODE_ONE

        val listener = object : Player.Listener {
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (!countedPlayActive) return

                if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) {
                    countedPlayCount++

                    if (countedPlayCount > countedPlayTarget) {
                        player.pause()
                        stopCountedPlay()
                        return
                    }
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (!countedPlayActive) return

                if (mediaItem?.mediaId != countedOriginalId) {
                    stopCountedPlay()
                }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                if (countedPlayActive && repeatMode != Player.REPEAT_MODE_ONE) {
                    stopCountedPlay(restoreRepeatMode = false)
                }
            }
        }

        countedPlayListener = listener
        player.addListener(listener)
    }

    fun stopCountedPlay(restoreRepeatMode: Boolean = true) {
        if (!countedPlayActive) return

        countedPlayActive = false
        countedPlayTarget = 0
        countedPlayCount = 0
        countedOriginalId = null

        countedPlayListener?.let {
            playerProvider().removeListener(it)
        }
        countedPlayListener = null

        if (restoreRepeatMode) {
            playerProvider().repeatMode = Player.REPEAT_MODE_OFF
        }
    }

    fun release() {
        alarmScheduler.cancel()
        stopCountedPlay()
        endOfTrackTimerSongId = null
    }

    private companion object {
        const val TAG = "PlaybackTimerController"
    }
}
