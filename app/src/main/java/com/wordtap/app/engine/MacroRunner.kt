package com.wordtap.app.engine

import android.os.SystemClock
import com.wordtap.app.model.Macro
import com.wordtap.app.model.MatchMode
import com.wordtap.app.model.NotFoundAction
import com.wordtap.app.model.RunOutcome
import com.wordtap.app.model.RunRecord
import com.wordtap.app.model.Step
import com.wordtap.app.model.StepOutcome
import com.wordtap.app.model.StepResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * Runs a macro (all repeats). Cancelling the calling coroutine stops it immediately.
 * [confirm] asks the person "tap this?" and returns true to tap, false to skip the step.
 * [onRecord] receives one history record when the run ends, however it ends.
 */
class MacroRunner(
    private val engine: Engine,
    private val confirm: suspend (String) -> Boolean,
    private val onRecord: (RunRecord) -> Unit,
) {
    private class Located(val target: Target?, val scrolls: Int)

    suspend fun run(macro: Macro) {
        val state = RunStatus.state
        val startedAt = System.currentTimeMillis()
        val results = mutableListOf<StepResult>()
        val rounds = macro.repeatCount.coerceAtLeast(1)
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
                    val located = locate(step) { scroll -> state.value = running(scroll) }
                    var target = located.target

                    if (target == null) {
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
                        target = engine.targets.find(step, allowOcr = false) ?: target
                    }
                    if (!engine.tapper.tap(target)) {
                        results += result(round, index, step, StepOutcome.TAP_FAILED, located.scrolls, stepStart, target.via.label)
                        outcome = RunOutcome.FAILED
                        message = "could not tap \"${step.word}\""
                        state.value = RunState.Failed(macro.name, message)
                        break@outer
                    }
                    results += result(round, index, step, StepOutcome.TAPPED, located.scrolls, stepStart, target.via.label)
                    engine.awaitLanded(step)
                }
                if (round < rounds) delay(macro.repeatDelayMs)
            }
            if (outcome == RunOutcome.FINISHED) state.value = RunState.Finished(macro.name)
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

    private fun result(
        round: Int,
        index: Int,
        step: Step,
        outcome: StepOutcome,
        scrolls: Int,
        startedMs: Long,
        via: String,
    ) = StepResult(round, index + 1, step.word, outcome, scrolls, SystemClock.uptimeMillis() - startedMs, via)

    /** Waits briefly for the word, then (if allowed) scrolls to look for it. */
    private suspend fun locate(step: Step, onScroll: (Int) -> Unit): Located {
        val canScroll = step.autoScroll && step.mode != MatchMode.POSITION
        val waitMs = if (canScroll) minOf(step.timeoutMs, SCROLL_GRACE_MS) else step.timeoutMs
        val deadline = SystemClock.uptimeMillis() + waitMs
        while (true) {
            engine.targets.find(step)?.let { return Located(it, 0) }
            if (SystemClock.uptimeMillis() >= deadline) break
            delay(POLL_INTERVAL_MS)
        }
        return if (canScroll) scrollSearch(step, onScroll) else Located(null, 0)
    }

    /**
     * Scrolls down until the word appears, the end of the list is reached or the scroll limit is hit,
     * then does the same upwards. Stops early when a scroll no longer changes the screen.
     */
    private suspend fun scrollSearch(step: Step, onScroll: (Int) -> Unit): Located {
        engine.awaitSettled(maxMs = PRESETTLE_MS, firstDelayMs = PRESETTLE_FIRST_DELAY_MS)
        var scrolls = 0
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
                engine.targets.find(step, fastOcr = true)?.let { return Located(it, scrolls) }
                // Two empty snapshots (a screen with no accessibility text) say nothing about the end of the list.
                val readable = before.isNotEmpty() || after.isNotEmpty()
                val unchanged = readable && ScreenSignature.similarity(before, after) >= END_SIMILARITY
                if (!moved || unchanged) break
            }
        }
        return Located(null, scrolls)
    }

    private companion object {
        const val START_DELAY_SECONDS = 3
        const val POLL_INTERVAL_MS = 300L
        const val SCROLL_GRACE_MS = 2_500L
        const val PRESETTLE_MS = 2_000L
        const val PRESETTLE_FIRST_DELAY_MS = 200L
        const val SCROLL_SETTLE_MS = 1_500L
        const val SCROLL_FIRST_DELAY_MS = 400L
        const val SCROLL_INTERVAL_MS = 250L
        const val END_SIMILARITY = 0.98
        const val MAX_RESULTS = 300
    }
}
