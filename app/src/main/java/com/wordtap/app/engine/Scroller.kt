package com.wordtap.app.engine

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Scrolls the screen one page: the largest scrollable list first, a swipe gesture as fallback. */
class Scroller(
    private val service: AccessibilityService,
    private val nodes: NodeFinder,
    private val tapper: Tapper,
) {
    enum class Direction { DOWN, UP }

    /** Returns false if nothing could be scrolled. */
    suspend fun scroll(direction: Direction): Boolean {
        val list = withContext(Dispatchers.Default) { nodes.largestScrollable() }
        if (list != null) {
            val action = if (direction == Direction.DOWN) {
                AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
            } else {
                AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
            }
            if (list.performAction(action)) return true
        }
        val metrics = service.resources.displayMetrics
        val x = metrics.widthPixels / 2f
        val top = metrics.heightPixels * SWIPE_TOP
        val bottom = metrics.heightPixels * SWIPE_BOTTOM
        return if (direction == Direction.DOWN) {
            tapper.swipe(x, bottom, x, top, SWIPE_MS)
        } else {
            tapper.swipe(x, top, x, bottom, SWIPE_MS)
        }
    }

    private companion object {
        const val SWIPE_TOP = 0.3f
        const val SWIPE_BOTTOM = 0.7f
        const val SWIPE_MS = 350L
    }
}
