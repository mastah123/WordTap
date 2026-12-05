package com.wordtap.app.engine

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import com.wordtap.app.model.Macro
import com.wordtap.app.model.Step
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Runs a macro step by step. Cancelling the calling coroutine stops it immediately. */
class MacroRunner(service: AccessibilityService) {
    private val finder = NodeFinder(service)
    private val tapper = Tapper(service)

    suspend fun run(macro: Macro) {
        val state = RunStatus.state
        try {
            for (second in START_DELAY_SECONDS downTo 1) {
                state.value = RunState.Countdown(macro.name, second)
                delay(1_000)
            }
            for ((index, step) in macro.steps.withIndex()) {
                state.value = RunState.Running(macro.name, index + 1, macro.steps.size, step.word)
                val node = waitForNode(step)
                if (node == null) {
                    state.value = RunState.Failed(macro.name, "\"${step.word}\" not found")
                    return
                }
                if (!tapper.tap(node)) {
                    state.value = RunState.Failed(macro.name, "could not tap \"${step.word}\"")
                    return
                }
                delay(AFTER_TAP_DELAY_MS)
            }
            state.value = RunState.Finished(macro.name)
        } catch (e: CancellationException) {
            state.value = RunState.Stopped(macro.name)
            throw e
        }
    }

    private suspend fun waitForNode(step: Step): AccessibilityNodeInfo? {
        val deadline = SystemClock.uptimeMillis() + step.timeoutMs
        while (true) {
            val node = withContext(Dispatchers.Default) { finder.find(step) }
            if (node != null) return node
            if (SystemClock.uptimeMillis() >= deadline) return null
            delay(POLL_INTERVAL_MS)
        }
    }

    private companion object {
        const val START_DELAY_SECONDS = 3
        const val AFTER_TAP_DELAY_MS = 800L
        const val POLL_INTERVAL_MS = 300L
    }
}
