package com.wordtap.app.engine

import com.wordtap.app.model.Observation
import com.wordtap.app.model.PendingEntry
import com.wordtap.app.model.Region
import com.wordtap.app.model.StepLearning
import java.util.Locale

/** Pure rules for turning verified successes into hints. Hints are shortcuts: the word is always confirmed. */
object LearningMath {
    const val MAX_OBSERVATIONS = 20
    const val MIN_OBSERVATIONS = 3
    const val MAX_MISSES = 2
    private const val MIN_FAST_SCROLLS = 2
    private const val MIN_NEAR_PX = 120
    private const val NEAR_FACTOR = 1.5f
    private const val MAX_TIMEOUT_FACTOR = 3
    private const val MAX_ADAPTIVE_MS = 60_000L

    /** Median place where the word shows up without scrolling, or null until there is enough data. */
    fun regionHint(observations: List<Observation>): Region? {
        val still = observations.filter { it.scrolls == 0 }
        if (still.size < MIN_OBSERVATIONS) return null
        return Region(
            median(still.map { it.region.left }),
            median(still.map { it.region.top }),
            median(still.map { it.region.right }),
            median(still.map { it.region.bottom }),
        )
    }

    /** How many pages to scroll quickly before checking: one fewer than the fewest ever needed. 0 = no hint. */
    fun scrollHint(observations: List<Observation>): Int {
        if (observations.size < MIN_OBSERVATIONS) return 0
        val scrolled = observations.filter { it.scrolls > 0 }
        if (scrolled.size * 2 < observations.size) return 0
        val fast = scrolled.minOf { it.scrolls } - 1
        return if (fast >= MIN_FAST_SCROLLS) fast else 0
    }

    /** Never shorter than the person's wait time. Extended (up to 3x) when screens have been loading slowly. */
    fun adaptiveTimeoutMs(baseMs: Long, observations: List<Observation>): Long {
        val times = observations.filter { it.scrolls == 0 }.map { it.findMillis }.sorted()
        if (times.size < MIN_OBSERVATIONS) return baseMs
        val slowest = times[((times.size - 1) * 0.9).toInt()]
        val wanted = slowest * 3 / 2 + 500
        return if (wanted > baseMs) minOf(wanted, baseMs * MAX_TIMEOUT_FACTOR, MAX_ADAPTIVE_MS) else baseMs
    }

    /** True if the word was found close to where the hint said. */
    fun isNear(found: Region, hint: Region): Boolean {
        val limit = maxOf(hint.right - hint.left, hint.bottom - hint.top, MIN_NEAR_PX) * NEAR_FACTOR
        val dx = found.centerX - hint.centerX
        val dy = found.centerY - hint.centerY
        return dx * dx + dy * dy <= limit * limit
    }

    fun merge(existing: StepLearning?, pending: PendingEntry, now: Long) = StepLearning(
        profile = pending.profile,
        stepId = pending.stepId,
        observations = ((existing?.observations ?: emptyList()) + pending.observations).takeLast(MAX_OBSERVATIONS),
        misses = existing?.misses ?: 0,
        updatedAt = now,
    )

    /** A hit clears the miss count. Two misses in a row drop everything learned for the step. */
    fun applyResult(current: StepLearning, hit: Boolean, now: Long): StepLearning {
        if (hit) return current.copy(misses = 0, updatedAt = now)
        val misses = current.misses + 1
        return if (misses >= MAX_MISSES) {
            current.copy(observations = emptyList(), misses = 0, updatedAt = now)
        } else {
            current.copy(misses = misses, updatedAt = now)
        }
    }

    fun positionLabel(region: Region, width: Int, height: Int): String {
        if (width <= 0 || height <= 0) return "somewhere"
        val col = (region.centerX / width * 3).toInt().coerceIn(0, 2)
        val row = (region.centerY / height * 3).toInt().coerceIn(0, 2)
        val rows = listOf("top", "middle", "bottom")
        val cols = listOf("left", "center", "right")
        return when {
            row == 1 && col == 1 -> "in the center"
            col == 1 -> "at the ${rows[row]}"
            row == 1 -> "on the ${cols[col]}"
            else -> "at the ${rows[row]} ${cols[col]}"
        }
    }

    /** One readable line for the learning log. */
    fun describe(learning: StepLearning): String {
        val obs = learning.observations
        if (obs.isEmpty()) return "Nothing learned yet"
        if (obs.size < MIN_OBSERVATIONS) return "Learning: ${obs.size} of $MIN_OBSERVATIONS runs"
        val parts = mutableListOf<String>()
        regionHint(obs)?.let {
            parts.add("usually ${positionLabel(it, learning.profile.width, learning.profile.height)}")
        }
        val scrolled = obs.filter { it.scrolls > 0 }
        if (scrolled.size * 2 >= obs.size) parts.add("about ${median(scrolled.map { it.scrolls })} scrolls")
        val times = obs.filter { it.scrolls == 0 }.map { it.findMillis }
        if (times.size >= MIN_OBSERVATIONS) {
            parts.add("found in about " + String.format(Locale.US, "%.1f", median(times) / 1000.0) + "s")
        }
        parts.add("${obs.size} runs")
        if (learning.misses > 0) parts.add("${learning.misses} recent miss")
        return parts.joinToString(", ")
    }

    private fun median(values: List<Int>): Int = values.sorted()[values.size / 2]

    private fun median(values: List<Long>): Long = values.sorted()[values.size / 2]
}
