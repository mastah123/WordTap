package com.wordtap.app.engine

import android.graphics.Rect
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import com.wordtap.app.model.MatchMode
import com.wordtap.app.model.Region
import com.wordtap.app.model.Step
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class FoundVia(val label: String) {
    ACCESSIBILITY("accessibility"),
    OCR("OCR"),
    POSITION("position"),
}

/** Something to tap: an accessibility node (preferred) or a plain screen rectangle (OCR / position). */
data class Target(
    val node: AccessibilityNodeInfo?,
    val bounds: Rect,
    val via: FoundVia = FoundVia.POSITION,
)

/** Looks in the accessibility tree first, then falls back to OCR (throttled, as screenshots are rate limited). */
class TargetFinder(private val nodes: NodeFinder, private val ocr: OcrFinder) {
    private var lastOcrAt = 0L

    /**
     * [fastOcr] shortens the OCR throttle, used while scrolling when every page must be checked.
     * [regionHint] is where the word was usually found. It picks between several matches and lets OCR
     * read that area first. It never replaces the check that the word is really there.
     */
    suspend fun find(
        step: Step,
        allowOcr: Boolean = true,
        fastOcr: Boolean = false,
        regionHint: Region? = null,
    ): Target? {
        if (step.mode == MatchMode.POSITION) {
            return step.region?.let { Target(null, it.toRect(), FoundVia.POSITION) }
        }
        val preferred = regionHint ?: step.region
        val fromTree = withContext(Dispatchers.Default) {
            nodes.findAll(step).mapNotNull { node ->
                val bounds = Rect()
                node.getBoundsInScreen(bounds)
                if (bounds.isEmpty()) null else Target(node, bounds, FoundVia.ACCESSIBILITY)
            }
        }
        pickClosest(fromTree, preferred)?.let { return it }
        if (!allowOcr) return null

        val now = SystemClock.uptimeMillis()
        val minGap = if (fastOcr) FAST_OCR_INTERVAL_MS else OCR_MIN_INTERVAL_MS
        if (now - lastOcrAt < minGap) return null
        lastOcrAt = now
        return pickClosest(ocr.findAll(step, regionHint).map { Target(null, it, FoundVia.OCR) }, preferred)
    }

    /** With several matches, prefer the one nearest to where the word usually is. */
    private fun pickClosest(targets: List<Target>, region: Region?): Target? {
        if (targets.isEmpty()) return null
        if (region == null) return targets.first()
        return targets.minBy { distanceSq(it.bounds, region) }
    }

    private fun distanceSq(bounds: Rect, region: Region): Float {
        val dx = bounds.exactCenterX() - region.centerX
        val dy = bounds.exactCenterY() - region.centerY
        return dx * dx + dy * dy
    }

    private companion object {
        const val OCR_MIN_INTERVAL_MS = 1_200L
        const val FAST_OCR_INTERVAL_MS = 450L
    }
}
