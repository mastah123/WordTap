package com.wordtap.app.engine

import kotlinx.coroutines.flow.MutableStateFlow

sealed interface RunState {
    data object Idle : RunState
    data class Countdown(val macroName: String, val seconds: Int) : RunState
    data class Running(
        val macroName: String,
        val step: Int,
        val total: Int,
        val word: String,
        val round: Int = 1,
        val rounds: Int = 1,
        /** 0 when not scrolling. */
        val scroll: Int = 0,
        val maxScroll: Int = 0,
    ) : RunState
    data class Finished(val macroName: String) : RunState
    data class Failed(val macroName: String, val reason: String) : RunState
    data class Stopped(val macroName: String) : RunState
}

object RunStatus {
    val state = MutableStateFlow<RunState>(RunState.Idle)
}

fun RunState.label(): String = when (this) {
    RunState.Idle -> "Idle"
    is RunState.Countdown -> "Starting \"$macroName\" in ${seconds}s. Switch to your target app."
    is RunState.Running -> buildString {
        append("Running \"$macroName\"")
        if (rounds > 1) append(" (run $round/$rounds)")
        append(": step $step/$total (\"$word\")")
        if (scroll > 0) append(", scrolling $scroll/$maxScroll")
    }
    is RunState.Finished -> "\"$macroName\" finished"
    is RunState.Failed -> "\"$macroName\" stopped: $reason"
    is RunState.Stopped -> "\"$macroName\" stopped by you"
}
