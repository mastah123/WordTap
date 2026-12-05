package com.wordtap.app.engine

import android.os.SystemClock
import com.wordtap.app.data.LearningRepository
import com.wordtap.app.model.Macro
import com.wordtap.app.model.MatchMode
import com.wordtap.app.model.NotFoundAction
import com.wordtap.app.model.Observation
import com.wordtap.app.model.PendingEntry
import com.wordtap.app.model.Profile
import com.wordtap.app.model.Region
import com.wordtap.app.model.RunOutcome
import com.wordtap.app.model.RunRecord
import com.wordtap.app.model.Step
import com.wordtap.app.model.StepLearning
import com.wordtap.app.model.StepOutcome
import com.wordtap.app.model.StepResult
import com.wordtap.app.model.learningKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * Runs a macro (all repeats). Cancelling the calling coroutine stops it immediately.
 * [confirm] asks the person "tap this?" and returns true to tap, false to skip the step.
 * [learning] supplies and stores hints (only from runs that finish). [onRecord] receives one history record.
 */
class MacroRunner(
    private val engine: Engine,
    private val confirm: suspend (String) -> Boolean,
    private val learning: LearningRepository,
    private val onRecord: (RunRecord) -> Unit,
) {
    private class Located(val target: Target?, val scrolls: Int, val fastScrolls: Int, val findMillis: Long)

    private class Hints(val region: Region?, val fastScrolls: Int, val timeoutMs: Long) {
        val any: Boolean get() = region != null || fastScrolls > 0
    }

    private class Pending(val profile: Profile, val stepId: String) {
        val observations = mutableListOf<Observation>()
    }

    suspend fun run(macro: Macro) {
        val state = RunStatus.state
        val startedAt = System.currentTimeMillis()
        val results = mutableListOf<StepResult>()
        val rounds = macro.repeatCount.coerceAtLeast(1)
        val learningOn = !learning.isPaused()
        val learned: MutableMap<String, StepLearning> =
            if (learningOn) learning.loadAll().toMutableMap() else mutableMapOf()
        val pending = mutableMapOf<String, Pending>()
        var outcome = RunOutcome.FINISHED
        var message = ""
        try {
            for (second in START_DELAY_SECONDS downTo 1) {
                state.value = RunState.Countdown(macro.name, second)
                delay(1_000)
            }
            outer@ for (round in 1..rounds) {
                for ((index, step) in macro.steps.withIndex()) {
                    val stepStart = SystemClock.uptimeMillis()
                    fun running(scroll: Int = 0) = RunState.Running(
                        macro.name, index + 1, macro.steps.size, step.word, round, rounds, scroll, step.maxScrolls,
                    )
                    state.value = running()

                    val canLearn = learningOn && step.mode != MatchMode.POSITION
                    val profile = if (canLearn) engine.currentProfile() else null
                    val key = if (profile != null) learningKey(profile, step.id) else null
                    val observations = if (key != null) learned[key]?.observations.orEmpty() else emptyList()
                    val hints = Hints(
                        LearningMath.regionHint(observations),
                        LearningMath.scrollHint(observations),
                        LearningMath.adaptiveTimeoutMs(step.timeoutMs, observations),
                    )

                    val located = locate(step, hints) { scroll -> state.value = running(scroll) }
                    var target = located.target
                    if (target == null) {
                        if (key != null && profile != null && hints.any) {
                            recordResult(key, profile, step.id, false, learned)
                        }
                        val reason = if (located.scrolls > 0) {
                            "\"${step.word}\" not found after ${located.scrolls} scrolls"
                        } else {
                            "\"${step.word}\" not found"
                        }
                        if (step.onNotFound == NotFoundAction.SKIP) {
                            results += result(round, index, step, StepOutcome.SKIPPED, located.scrolls, stepStart, "")
                            continue
                        }
                        results += result(round, index, step, StepOutcome.NOT_FOUND, located.scrolls, stepStart, "")
                        outcome = RunOutcome.FAILED
                        message = reason
                        state.value = RunState.Failed(macro.name, reason)
                        break@outer
                    }
                    if (step.confirmBeforeTap) {
                        if (!confirm(step.word)) {
                            results += result(round, index, step, StepOutcome.DECLINED, located.scrolls, stepStart, "")
                            continue
                        }
                        target = engine.targets.find(step, allowOcr = false, regionHint = hints.region) ?: target
                    }
                    val before = engine.snapshot()
                    if (!engine.tapper.tap(target)) {
                        results += result(round, index, step, StepOutcome.TAP_FAILED, located.scrolls, stepStart, target.via.label)
                        outcome = RunOutcome.FAILED
                        message = "could not tap \"${step.word}\""
                        state.value = RunState.Failed(macro.name, message)
                        break@outer
                    }
                    results += result(round, index, step, StepOutcome.TAPPED, located.scrolls, stepStart, target.via.label)
                    val verified = engine.awaitLanded(step, before)

                    // Only verified successes teach anything: found, tapped, and the next screen appeared.
                    if (key != null && profile != null && verified) {
                        val found = Region(target.bounds.left, target.bounds.top, target.bounds.right, target.bounds.bottom)
                        pending.getOrPut(key) { Pending(profile, step.id) }.observations +=
                            Observation(found, located.scrolls, located.findMillis, target.via.label)
                        if (hints.any) {
                            val hintRegion = hints.region
                            val regionOk = hintRegion == null || LearningMath.isNear(found, hintRegion)
                            val scrollOk = located.fastScrolls == 0 ||
                                located.scrolls <= located.fastScrolls + SCROLL_HIT_SLACK
                            recordResult(key, profile, step.id, regionOk && scrollOk, learned)
                        }
                    }
                }
                if (round < rounds) delay(macro.repeatDelayMs)
            }
            if (outcome == RunOutcome.FINISHED) {
                // Failed or stopped runs are never learned from, so mistakes cannot become habits.
                if (pending.isNotEmpty()) {
                    learning.commit(pending.values.map { PendingEntry(it.profile, it.stepId, it.observations.toList()) })
                }
                state.value = RunState.Finished(macro.name)
            }
        } catch (e: CancellationException) {
            outcome = RunOutcome.STOPPED
            message = "Stopped by you"
            state.value = RunState.Stopped(macro.name)
            throw e
        } finally {
            onRecord(
                RunRecord(
                    macroName = macro.name,
                    startedAt = startedAt,
                    durationMs = System.currentTimeMillis() - startedAt,
                    outcome = outcome,
                    message = message,
                    rounds = rounds,
                    steps = results.takeLast(MAX_RESULTS),
                ),
            )
        }
    }

    private fun recordResult(
        key: String,
        profile: Profile,
        stepId: String,
        hit: Boolean,
        learned: MutableMap<String, StepLearning>,
    ) {
        learning.recordResult(profile, stepId, hit)?.let { learned[key] = it }
    }

    private fun result(
        round: Int,
        index: Int,
        step: Step,
        outcome: StepOutcome,
        scrolls: Int,
        startedMs: Long,
        via: String,
    ) = StepResult(round, index + 1, step.word, outcome, scrolls, SystemClock.uptimeMillis() - startedMs, via)

    /** Waits briefly for the word, then (if allowed) scrolls to look for it. Hints only shorten the path. */
    private suspend fun locate(step: Step, hints: Hints, onScroll: (Int) -> Unit): Located {
        val startedAt = SystemClock.uptimeMillis()
        val canScroll = step.autoScroll && step.mode != MatchMode.POSITION
        val waitMs = when {
            !canScroll -> hints.timeoutMs
            hints.fastScrolls > 0 -> minOf(hints.timeoutMs, FAST_GRACE_MS)
            hints.timeoutMs > step.timeoutMs -> hints.timeoutMs
            else -> minOf(step.timeoutMs, SCROLL_GRACE_MS)
        }
        val deadline = startedAt + waitMs
        while (true) {
            engine.targets.find(step, regionHint = hints.region)?.let {
                return Located(it, 0, 0, SystemClock.uptimeMillis() - startedAt)
            }
            if (SystemClock.uptimeMillis() >= deadline) break
            delay(POLL_INTERVAL_MS)
        }
        return if (canScroll) scrollSearch(step, hints, onScroll, startedAt) else Located(null, 0, 0, 0)
    }

    /**
     * With a scroll hint, first scrolls quickly to just before where the word usually is.
     * Then scrolls down until the word appears, the end of the list is reached or the limit is hit,
     * and does the same upwards. Stops early when a scroll no longer changes the screen.
     */
    private suspend fun scrollSearch(step: Step, hints: Hints, onScroll: (Int) -> Unit, startedAt: Long): Located {
        engine.awaitSettled(maxMs = PRESETTLE_MS, firstDelayMs = PRESETTLE_FIRST_DELAY_MS)
        var scrolls = 0
        var fastDone = 0
        if (hints.fastScrolls > 0) {
            while (fastDone < hints.fastScrolls && scrolls < step.maxScrolls) {
                val moved = engine.scroller.scroll(Scroller.Direction.DOWN)
                scrolls++
                fastDone++
                onScroll(scrolls)
                delay(FAST_SCROLL_MS)
                if (!moved) break
            }
            engine.awaitSettled(
                maxMs = SCROLL_SETTLE_MS,
                firstDelayMs = SCROLL_FIRST_DELAY_MS,
                intervalMs = SCROLL_INTERVAL_MS,
            )
            engine.targets.find(step, fastOcr = true)?.let {
                return Located(it, scrolls, fastDone, SystemClock.uptimeMillis() - startedAt)
            }
        }
        for (direction in listOf(Scroller.Direction.DOWN, Scroller.Direction.UP)) {
            while (scrolls < step.maxScrolls) {
                val before = engine.snapshot()
                val moved = engine.scroller.scroll(direction)
                scrolls++
                onScroll(scrolls)
                val after = engine.awaitSettled(
                    maxMs = SCROLL_SETTLE_MS,
                    firstDelayMs = SCROLL_FIRST_DELAY_MS,
                    intervalMs = SCROLL_INTERVAL_MS,
                )
                engine.targets.find(step, fastOcr = true)?.let {
                    return Located(it, scrolls, fastDone, SystemClock.uptimeMillis() - startedAt)
                }
                // Two empty snapshots (a screen with no accessibility text) say nothing about the end of the list.
                val readable = before.isNotEmpty() || after.isNotEmpty()
                val unchanged = readable && ScreenSignature.similarity(before, after) >= END_SIMILARITY
                if (!moved || unchanged) break
            }
        }
        return Located(null, scrolls, fastDone, 0)
    }

    private companion object {
        const val START_DELAY_SECONDS = 3
        const val POLL_INTERVAL_MS = 300L
        const val SCROLL_GRACE_MS = 2_500L
        const val FAST_GRACE_MS = 700L
        const val FAST_SCROLL_MS = 450L
        const val PRESETTLE_MS = 2_000L
        const val PRESETTLE_FIRST_DELAY_MS = 200L
        const val SCROLL_SETTLE_MS = 1_500L
        const val SCROLL_FIRST_DELAY_MS = 400L
        const val SCROLL_INTERVAL_MS = 250L
        const val END_SIMILARITY = 0.98
        const val SCROLL_HIT_SLACK = 3
        const val MAX_RESULTS = 300
    }
}
