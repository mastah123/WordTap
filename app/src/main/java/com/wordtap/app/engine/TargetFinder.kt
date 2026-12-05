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
    ICON("icon"),
    POSITION("position"),
}

/** Something to tap: an accessibility node (preferred) or a plain screen rectangle (OCR / icon / position). */
data class Target(
    val node: AccessibilityNodeInfo?,
    val bounds: Rect,
    val via: FoundVia = FoundVia.POSITION,
)

/**
 * Looks in the accessibility tree first, then falls back to OCR. ICON steps use image matching instead.
 * Anything that needs a screenshot is throttled, as Android rate-limits them.
 */
class TargetFinder(
    private val nodes: NodeFinder,
    private val ocr: OcrFinder,
    private val icons: IconFinder,
) {
    private var lastShotAt = 0L

    /**
     * [fastOcr] shortens the screenshot throttle, used while scrolling when every page must be checked.
     * [regionHint] is where the word was usually found. It picks between several matches and lets OCR or
     * icon matching look there first. It never replaces the check that the target is really there.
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
        if (step.mode == MatchMode.ICON) {
            if (!allowOcr || !claimScreenshot(fastOcr)) return null
            return pickClosest(icons.findAll(step, preferred).map { Target(null, it, FoundVia.ICON) }, preferred)
        }

        val fromTree = withContext(Dispatchers.Default) {
            nodes.findAll(step).mapNotNull { node ->
                val bounds = Rect()
                node.getBoundsInScreen(bounds)
                if (bounds.isEmpty()) null else Target(node, bounds, FoundVia.ACCESSIBILITY)
            }
        }
        pickClosest(fromTree, preferred)?.let { return it }
        if (!allowOcr || !claimScreenshot(fastOcr)) return null
        return pickClosest(ocr.findAll(step, regionHint).map { Target(null, it, FoundVia.OCR) }, preferred)
    }

    private fun claimScreenshot(fast: Boolean): Boolean {
        val now = SystemClock.uptimeMillis()
        val minGap = if (fast) FAST_SHOT_INTERVAL_MS else SHOT_INTERVAL_MS
        if (now - lastShotAt < minGap) return false
        lastShotAt = now
        return true
    }

    /** With several matches, prefer the one nearest to where the target usually is. */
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
        const val SHOT_INTERVAL_MS = 1_200L
        const val FAST_SHOT_INTERVAL_MS = 450L
    }
}
