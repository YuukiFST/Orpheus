package com.yuukifst.orpheus.data.youtube

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class YouTubeInFlightShare<K, V> {
    private val mutex = Mutex()
    private val inFlight = mutableMapOf<K, InFlight<V>>()

    private class InFlight<V>(val deferred: Deferred<V>) {
        var waiters = 0
    }

    /**
     * [scope] must outlive callers (extractor-owned SupervisorJob + IO).
     * Do not pass a ViewModel/prefetch Job as [scope] — cancelling the waiter
     * must not cancel other waiters' work.
     * With [cancelWhenAbandoned], the work is cancelled once its last waiter is, and that
     * waiter returns only after the work has finished cleaning up.
     */
    suspend fun share(
        key: K,
        scope: CoroutineScope,
        cancelWhenAbandoned: Boolean = false,
        compute: suspend () -> V,
    ): V {
        val entry = mutex.withLock {
            val shared = inFlight[key]?.takeIf { it.deferred.isActive }
                ?: InFlight(scope.async { compute() }).also { inFlight[key] = it }
            shared.waiters++
            shared
        }
        try {
            return entry.deferred.await()
        } finally {
            withContext(NonCancellable) {
                val abandoned = mutex.withLock {
                    entry.waiters--
                    val cancelNow = cancelWhenAbandoned && entry.waiters == 0 && entry.deferred.isActive
                    if (cancelNow) entry.deferred.cancel()
                    if (inFlight[key] === entry && !entry.deferred.isActive) inFlight.remove(key)
                    cancelNow
                }
                if (abandoned) entry.deferred.join()
            }
        }
    }
}
