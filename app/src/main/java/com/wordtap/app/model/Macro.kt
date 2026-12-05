package com.wordtap.app.model

import java.util.UUID

enum class MatchMode { EXACT, PARTIAL }

data class Step(
    val word: String,
    val mode: MatchMode = MatchMode.EXACT,
    val timeoutMs: Long = 5_000L,
)

data class Macro(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val steps: List<Step>,
)
