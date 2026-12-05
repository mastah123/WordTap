package com.wordtap.app.engine

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.wordtap.app.model.Step

/** Reads the accessibility tree of every on-screen window except our own. */
class NodeFinder(private val service: AccessibilityService) {

    /** All visible nodes whose text or description matches the step. */
    fun findAll(step: Step): List<AccessibilityNodeInfo> {
        val result = mutableListOf<AccessibilityNodeInfo>()
        for (root in roots()) {
            walk(root, 0) { node ->
                if (result.size < MAX_MATCHES && node.isVisibleToUser && matches(node, step)) result.add(node)
            }
        }
        return result
    }

    /** Lowercase visible texts, used as a snapshot of "which screen is this". Ignores the system UI. */
    fun visibleTexts(): Set<String> {
        val out = LinkedHashSet<String>()
        for (root in roots(includeSystemUi = false)) {
            walk(root, 0) { node ->
                if (out.size < MAX_TEXTS && node.isVisibleToUser) {
                    for (raw in listOf(node.text, node.contentDescription)) {
                        val t = raw?.toString()?.trim()
                        if (!t.isNullOrEmpty() && t.length in MIN_TEXT..MAX_TEXT) out.add(t.lowercase())
                    }
                }
            }
        }
        return out
    }

    /** The most specific label of a node around the box (the smallest node wins), or null. */
    fun textInRegion(box: Rect): String? {
        var best: String? = null
        var bestArea = Long.MAX_VALUE
        for (root in roots()) {
            walk(root, 0) { node ->
                val label = labelOf(node)
                if (label != null && node.isVisibleToUser) {
                    val r = Rect()
                    node.getBoundsInScreen(r)
                    val related = box.contains(r.centerX(), r.centerY()) || r.contains(box.centerX(), box.centerY())
                    val area = r.width().toLong() * r.height()
                    if (related && area > 0 && area < bestArea) {
                        best = label
                        bestArea = area
                    }
                }
            }
        }
        return best?.take(MAX_LABEL)
    }

    /** Package of the app the person is looking at (not the keyboard, system UI or WordTap). */
    fun foregroundPackage(): String {
        val apps = service.windows.filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
        val window = apps.firstOrNull { it.isActive } ?: apps.maxByOrNull { it.layer }
        val pkg = window?.root?.packageName?.toString() ?: service.rootInActiveWindow?.packageName?.toString()
        return pkg ?: UNKNOWN_PACKAGE
    }

    /** The biggest visible scrollable node (normally the main list), or null. */
    fun largestScrollable(): AccessibilityNodeInfo? {
        var best: AccessibilityNodeInfo? = null
        var bestArea = 0L
        for (root in roots()) {
            walk(root, 0) { node ->
                if (node.isScrollable && node.isVisibleToUser) {
                    val r = Rect()
                    node.getBoundsInScreen(r)
                    val area = r.width().toLong() * r.height()
                    if (area > bestArea) {
                        best = node
                        bestArea = area
                    }
                }
            }
        }
        return best
    }

    fun roots(includeSystemUi: Boolean = true): List<AccessibilityNodeInfo> {
        val result = mutableListOf<AccessibilityNodeInfo>()
        service.windows.forEach { window -> window.root?.let { result.add(it) } }
        if (result.isEmpty()) service.rootInActiveWindow?.let { result.add(it) }
        // Never read our own windows, so the macro ignores WordTap's buttons and panels.
        return result.filter { root ->
            val pkg = root.packageName?.toString()
            pkg != service.packageName && (includeSystemUi || pkg != SYSTEM_UI)
        }
    }

    private fun labelOf(node: AccessibilityNodeInfo): String? {
        val text = node.text?.toString()?.trim()
        if (!text.isNullOrEmpty()) return text
        val description = node.contentDescription?.toString()?.trim()
        return if (!description.isNullOrEmpty()) description else null
    }

    private fun matches(node: AccessibilityNodeInfo, step: Step): Boolean =
        TextMatcher.matches(node.text, step.word, step.mode) ||
            TextMatcher.matches(node.contentDescription, step.word, step.mode)

    private fun walk(node: AccessibilityNodeInfo, depth: Int, visit: (AccessibilityNodeInfo) -> Unit) {
        if (depth > MAX_DEPTH) return
        visit(node)
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            walk(child, depth + 1, visit)
        }
    }

    private companion object {
        const val MAX_DEPTH = 40
        const val MAX_MATCHES = 20
        const val MAX_TEXTS = 80
        const val MIN_TEXT = 2
        const val MAX_TEXT = 40
        const val MAX_LABEL = 60
        const val SYSTEM_UI = "com.android.systemui"
        const val UNKNOWN_PACKAGE = "unknown"
    }
}
