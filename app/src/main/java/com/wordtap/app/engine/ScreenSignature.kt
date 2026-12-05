package com.wordtap.app.engine

/** Pure helpers for comparing "which texts are visible" snapshots of the screen. */
object ScreenSignature {
    private val dynamicText = Regex("""\d{1,2}[:.]\d{2}|\b\d{2,}\b""")

    /** 1.0 = identical, 0.0 = nothing in common. */
    fun similarity(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() && b.isEmpty()) return 1.0
        return a.intersect(b).size.toDouble() / a.union(b).size
    }

    /** Share of the expected texts that are present now. Empty expectation counts as fully matched. */
    fun containment(expected: Collection<String>, current: Set<String>): Double {
        if (expected.isEmpty()) return 1.0
        return expected.count { it in current }.toDouble() / expected.size
    }

    /** Texts that appeared after the tap, which identify the new screen. */
    fun distinctive(before: Set<String>, after: Set<String>, limit: Int): List<String> =
        after.filterNot { it in before }.take(limit)

    /** Timers, clocks and counters change by themselves, so they make poor targets. */
    fun looksDynamic(text: String): Boolean = dynamicText.containsMatchIn(text)
}
