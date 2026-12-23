package com.yuukifst.orpheus.utils

import android.os.Trace
import java.util.concurrent.atomic.AtomicInteger

private val traceCookieGenerator = AtomicInteger()

inline fun <T> traceSection(label: String, block: () -> T): T {
    Trace.beginSection(label)
    try {
        return block()
    } finally {
        Trace.endSection()
    }
}

suspend fun <T> traceAsyncSection(label: String, block: suspend () -> T): T {
    val cookie = traceCookieGenerator.incrementAndGet()
    Trace.beginAsyncSection(label, cookie)
    try {
        return block()
    } finally {
        Trace.endAsyncSection(label, cookie)
    }
}
