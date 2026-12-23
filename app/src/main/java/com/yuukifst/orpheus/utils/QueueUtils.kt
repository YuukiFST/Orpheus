package com.yuukifst.orpheus.utils

import com.yuukifst.orpheus.data.model.Song
import kotlinx.coroutines.yield
import kotlin.random.Random

object QueueUtils {
    private const val SHUFFLE_YIELD_BATCH = 512

    private suspend fun generateShuffleOrderSuspending(
        size: Int,
        anchorIndex: Int,
        random: Random = Random.Default
    ): IntArray {
        if (size <= 1) return IntArray(size) { it }

        val clampedAnchor = anchorIndex.coerceIn(0, size - 1)
        val pool = IntArray(size - 1)
        var cursor = 0
        var workSinceYield = 0
        for (i in 0 until size) {
            if (i != clampedAnchor) {
                pool[cursor++] = i
            }
            workSinceYield++
            if (workSinceYield >= SHUFFLE_YIELD_BATCH) {
                workSinceYield = 0
                yield()
            }
        }

        for (i in pool.lastIndex downTo 1) {
            val swapIndex = random.nextInt(i + 1)
            if (i != swapIndex) {
                val tmp = pool[i]
                pool[i] = pool[swapIndex]
                pool[swapIndex] = tmp
            }
            workSinceYield++
            if (workSinceYield >= SHUFFLE_YIELD_BATCH) {
                workSinceYield = 0
                yield()
            }
        }

        val order = IntArray(size)
        var poolIndex = 0
        for (i in 0 until size) {
            order[i] = if (i == clampedAnchor) clampedAnchor else pool[poolIndex++]
            workSinceYield++
            if (workSinceYield >= SHUFFLE_YIELD_BATCH) {
                workSinceYield = 0
                yield()
            }
        }
        return order
    }

    suspend fun buildAnchoredShuffleQueueSuspending(
        currentQueue: List<Song>,
        anchorIndex: Int,
        startAtZero: Boolean = false,
        random: Random = Random.Default
    ): List<Song> {
        if (currentQueue.size <= 1) return currentQueue.toList()
        
        val order = if (startAtZero) {
             generateShuffleOrderStartAtZero(currentQueue.size, anchorIndex, random)
        } else {
             generateShuffleOrderSuspending(currentQueue.size, anchorIndex, random)
        }
        return List(order.size) { idx -> currentQueue[order[idx]] }
    }

    private suspend fun generateShuffleOrderStartAtZero(
        size: Int,
        anchorIndex: Int,
        random: Random = Random.Default
    ): IntArray {
        if (size <= 1) return IntArray(size) { it }
        val clampedAnchor = anchorIndex.coerceIn(0, size - 1)
        val pool = IntArray(size - 1)
        var cursor = 0
        var workSinceYield = 0
        
        for (i in 0 until size) {
            if (i != clampedAnchor) {
                pool[cursor++] = i
            }
            workSinceYield++
            if (workSinceYield >= SHUFFLE_YIELD_BATCH) {
                workSinceYield = 0
                yield()
            }
        }
        
        for (i in pool.lastIndex downTo 1) {
            val swapIndex = random.nextInt(i + 1)
            if (i != swapIndex) {
                val tmp = pool[i]
                pool[i] = pool[swapIndex]
                pool[swapIndex] = tmp
            }
            workSinceYield++
            if (workSinceYield >= SHUFFLE_YIELD_BATCH) {
                workSinceYield = 0
                yield()
            }
        }
        
        val order = IntArray(size)
        order[0] = clampedAnchor
        
        for (i in 0 until pool.size) {
            order[i + 1] = pool[i]
             workSinceYield++
            if (workSinceYield >= SHUFFLE_YIELD_BATCH) {
                workSinceYield = 0
                yield()
            }
        }
        
        return order
    }
}
