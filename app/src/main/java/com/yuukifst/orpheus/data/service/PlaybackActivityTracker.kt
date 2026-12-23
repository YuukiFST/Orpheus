package com.yuukifst.orpheus.data.service

import java.util.concurrent.atomic.AtomicBoolean

object PlaybackActivityTracker {
    private val active = AtomicBoolean(false)

    val isPlaybackActive: Boolean
        get() = active.get()

    fun setPlaybackActive(active: Boolean) {
        this.active.set(active)
    }
}
