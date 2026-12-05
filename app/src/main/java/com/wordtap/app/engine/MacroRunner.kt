package com.wordtap.app.engine

import android.os.SystemClock
import com.wordtap.app.model.Macro
import com.wordtap.app.model.NotFoundAction
import com.wordtap.app.model.Step
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * Runs a macro step by step. Cancelling the calling coroutine stops it immediately.
 * [confirm] asks the person "tap this?" and returns true to tap, false to skip the step.
 */
class MacroRunner(
    private val engine: Engine,
    private val confirm: suspend (String) -> Boolean,
) {

    suspend fun run(macro: Macro) {
        val state = RunStatus.state
        try {
            for (second in START_DELAY_SECONDS downTo 1) {
                state.value = RunState.Countdown(macro.name, second)
                delay(1_000)
            }
            for ((index, step) in macro.steps.withIndex()) {
                state.value = RunState.Running(macro.name, index + 1, macro.steps.size, step.word)
                var target = waitForTarget(step)
                if (target == null) {
                    if (step.onNotFound == NotFoundAction.SKIP) continue
                    state.value = RunState.Failed(macro.name, "\"${step.word}\" not found")
                    return
                }
                if (step.confirmBeforeTap) {
                    if (!confirm(step.word)) continue
                    target = engine.targets.find(step, allowOcr = false) ?: target
                }
                if (!engine.tapper.tap(target)) {
                    state.value = RunState.Failed(macro.name, "could not tap \"${step.word}\"")
                    return
                }
                engine.awaitLanded(step)
            }
            state.value = RunState.Finished(macro.name)
        } catch (e: CancellationException) {
            state.value = RunState.Stopped(macro.name)
            throw e
        }
    }

    private suspend fun waitForTarget(step: Step): Target? {
        val deadline = SystemClock.uptimeMillis() + step.timeoutMs
        while (true) {
            engine.targets.find(step)?.let { return it }
            if (SystemClock.uptimeMillis() >= deadline) return null
            delay(POLL_INTERVAL_MS)
        }
    }

    private companion object {
        const val START_DELAY_SECONDS = 3
        const val POLL_INTERVAL_MS = 300L
    }
}
