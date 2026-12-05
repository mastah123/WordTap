package com.wordtap.app.engine

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityNodeInfo
import com.wordtap.app.model.Step

/** Searches all on-screen windows for a node whose text or description matches a step. */
class NodeFinder(private val service: AccessibilityService) {

    fun find(step: Step): AccessibilityNodeInfo? {
        for (root in roots()) {
            search(root, step, 0)?.let { return it }
        }
        return null
    }

    private fun roots(): List<AccessibilityNodeInfo> {
        val result = mutableListOf<AccessibilityNodeInfo>()
        service.windows.forEach { window -> window.root?.let { result.add(it) } }
        if (result.isEmpty()) service.rootInActiveWindow?.let { result.add(it) }
        // Ignore our own windows so the macro never reads or taps WordTap itself.
        return result.filter { it.packageName?.toString() != service.packageName }
    }

    private fun search(node: AccessibilityNodeInfo, step: Step, depth: Int): AccessibilityNodeInfo? {
        if (depth > MAX_DEPTH) return null
        if (node.isVisibleToUser &&
            (TextMatcher.matches(node.text, step.word, step.mode) ||
                TextMatcher.matches(node.contentDescription, step.word, step.mode))
        ) {
            return node
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            search(child, step, depth + 1)?.let { return it }
        }
        return null
    }

    private companion object {
        const val MAX_DEPTH = 40
    }
}
