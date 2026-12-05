package com.wordtap.app.engine

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import com.wordtap.app.data.IconStore
import com.wordtap.app.model.Profile
import com.wordtap.app.model.Step
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Wires the detection, tap and scroll parts together. One instance lives as long as the service. */
class Engine(private val service: AccessibilityService) {
    val nodes = NodeFinder(service)
    val tapper = Tapper(service)
    private val ocr = OcrEngine()
    private val screenshotter = Screenshotter(service)
    val ocrFinder = OcrFinder(screenshotter, ocr)
    val targets = TargetFinder(nodes, ocrFinder, IconFinder(screenshotter, IconStore(service.applicationContext)))
    val scroller = Scroller(service, nodes, tapper)

    /** Lowercase visible texts of the screen right now. */
    suspend fun snapshot(): Set<String> = withContext(Dispatchers.Default) { nodes.visibleTexts() }

    /** The app, screen size and font size that learned hints belong to. */
    suspend fun currentProfile(): Profile {
        val pkg = withContext(Dispatchers.Default) { nodes.foregroundPackage() }
        val metrics = service.resources.displayMetrics
        val fontScale = (service.resources.configuration.fontScale * 20).roundToInt() / 20f
        return Profile(pkg, metrics.widthPixels, metrics.heightPixels, fontScale)
    }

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

    /**
     * After a tap: waits for the recorded "after" screen, or for the screen to settle if none was recorded.
     * Returns true only if the step is verified: the expected screen appeared, or the screen changed.
     */
    suspend fun awaitLanded(step: Step, before: Set<String>): Boolean {
        if (step.afterSignature.isEmpty()) {
            val after = awaitSettled()
            return ScreenSignature.similarity(before, after) < CHANGED_BELOW
        }
        val deadline = SystemClock.uptimeMillis() + LAND_TIMEOUT_MS
        while (SystemClock.uptimeMillis() < deadline) {
            if (ScreenSignature.containment(step.afterSignature, snapshot()) >= LAND_MATCH) return true
            delay(SETTLE_INTERVAL_MS)
        }
        return false
    }

    fun close() = ocr.close()

    private companion object {
        const val SETTLE_FIRST_DELAY_MS = 600L
        const val SETTLE_INTERVAL_MS = 400L
        const val SETTLE_MAX_MS = 3_000L
        const val LAND_TIMEOUT_MS = 4_000L
        const val LAND_MATCH = 0.5
        const val CHANGED_BELOW = 0.9
    }
}
