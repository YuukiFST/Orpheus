package com.yuukifst.orpheus.data.service

import java.util.concurrent.atomic.AtomicLong

object PlaybackClearGeneration {
    private val generation = AtomicLong(0L)

    fun current(): Long = generation.get()

    fun bump(): Long = generation.incrementAndGet()

    fun matches(token: Long): Boolean = generation.get() == token
}
