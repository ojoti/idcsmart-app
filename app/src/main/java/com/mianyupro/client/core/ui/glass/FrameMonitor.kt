package com.mianyupro.client.core.ui.glass

import androidx.compose.runtime.withFrameNanos

suspend fun measureAverageFrameMillis(
    frames: Int = 90,
    skipFrames: Int = 15,
    timeoutMillis: Long = 3000,
): Float {
    var last = 0L
    var sum = 0L
    var counted = 0
    var seen = 0
    val start = System.nanoTime()
    while (counted < frames && System.nanoTime() - start < timeoutMillis * 1_000_000L) {
        val now = withFrameNanos { it }
        if (last != 0L) {
            seen++
            if (seen > skipFrames) {
                sum += now - last
                counted++
            }
        }
        last = now
    }
    return if (counted == 0) 0f else (sum.toDouble() / counted / 1_000_000.0).toFloat()
}
