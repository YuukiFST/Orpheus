package com.yuukifst.orpheus.utils

import com.yuukifst.orpheus.data.model.Song
import kotlinx.coroutines.yield
import kotlin.random.Random

object QueueUtils {
    private const val SHUFFLE_YIELD_BATCH = 512

    private suspend fun generateShuffleOrder(
        size: Int,
        anchorIndex: Int,
        startAtZero: Boolean
    ): IntArray {
        val anchor = anchorIndex.coerceIn(0, size - 1)
        val pool = IntArray(size - 1) { if (it < anchor) it else it + 1 }

        for (i in pool.lastIndex downTo 1) {
            val swapIndex = Random.nextInt(i + 1)
            val swapped = pool[i]
            pool[i] = pool[swapIndex]
            pool[swapIndex] = swapped
            if (i % SHUFFLE_YIELD_BATCH == 0) yield()
        }

        val anchorPosition = if (startAtZero) 0 else anchor
        return IntArray(size) { position ->
            when {
                position == anchorPosition -> anchor
                position < anchorPosition -> pool[position]
                else -> pool[position - 1]
            }
        }
    }

    suspend fun buildAnchoredShuffleQueueSuspending(
        currentQueue: List<Song>,
        anchorIndex: Int,
        startAtZero: Boolean = false
    ): List<Song> {
        if (currentQueue.size <= 1) return currentQueue.toList()
        return generateShuffleOrder(currentQueue.size, anchorIndex, startAtZero).map(currentQueue::get)
    }
}
