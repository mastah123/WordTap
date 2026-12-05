package com.wordtap.app.engine

import kotlinx.coroutines.flow.MutableStateFlow

sealed interface RunState {
    data object Idle : RunState
    data class Countdown(val macroName: String, val seconds: Int) : RunState
    data class Running(val macroName: String, val step: Int, val total: Int, val word: String) : RunState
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
    is RunState.Running -> "Running \"$macroName\": step $step/$total (\"$word\")"
    is RunState.Finished -> "\"$macroName\" finished"
    is RunState.Failed -> "\"$macroName\" stopped: $reason"
    is RunState.Stopped -> "\"$macroName\" stopped by you"
}
