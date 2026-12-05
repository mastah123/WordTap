package com.wordtap.app.engine

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import com.wordtap.app.model.Step
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Wires the detection, tap and scroll parts together. One instance lives as long as the service. */
class Engine(service: AccessibilityService) {
    val nodes = NodeFinder(service)
    val tapper = Tapper(service)
    private val ocr = OcrEngine()
    val ocrFinder = OcrFinder(Screenshotter(service), ocr)
    val targets = TargetFinder(nodes, ocrFinder)
    val scroller = Scroller(service, nodes, tapper)

    /** Lowercase visible texts of the screen right now. */
    suspend fun snapshot(): Set<String> = withContext(Dispatchers.Default) { nodes.visibleTexts() }

    /** Waits until the visible texts stop changing (or time runs out) and returns the final snapshot. */
    suspend fun awaitSettled(
        maxMs: Long = SETTLE_MAX_MS,
        firstDelayMs: Long = SETTLE_FIRST_DELAY_MS,
        intervalMs: Long = SETTLE_INTERVAL_MS,
    ): Set<String> {
        delay(firstDelayMs)
        val deadline = SystemClock.uptimeMillis() + maxMs
        var previous = snapshot()
        while (SystemClock.uptimeMillis() < deadline) {
            delay(intervalMs)
            val current = snapshot()
            if (current == previous) return current
            previous = current
        }
        return previous
    }

    /** After a tap: wait for the recorded "after" screen, or just for the screen to settle if none was recorded. */
    suspend fun awaitLanded(step: Step) {
        if (step.afterSignature.isEmpty()) {
            awaitSettled()
            return
        }
        val deadline = SystemClock.uptimeMillis() + LAND_TIMEOUT_MS
        while (SystemClock.uptimeMillis() < deadline) {
            if (ScreenSignature.containment(step.afterSignature, snapshot()) >= LAND_MATCH) return
            delay(SETTLE_INTERVAL_MS)
        }
    }

    fun close() = ocr.close()

    private companion object {
        const val SETTLE_FIRST_DELAY_MS = 600L
        const val SETTLE_INTERVAL_MS = 400L
        const val SETTLE_MAX_MS = 3_000L
        const val LAND_TIMEOUT_MS = 4_000L
        const val LAND_MATCH = 0.5
    }
}
