package com.wordtap.app.model

import java.util.UUID

enum class RunOutcome { FINISHED, FAILED, STOPPED }

enum class StepOutcome { TAPPED, SKIPPED, NOT_FOUND, TAP_FAILED, DECLINED }

data class StepResult(
    val round: Int,
    val index: Int,
    val word: String,
    val outcome: StepOutcome,
    val scrolls: Int,
    val millis: Long,
    /** How the target was found: accessibility, OCR or position. Empty if it was not found. */
    val via: String,
)

data class RunRecord(
    val id: String = UUID.randomUUID().toString(),
    val macroName: String,
    val startedAt: Long,
    val durationMs: Long,
    val outcome: RunOutcome,
    val message: String,
    val rounds: Int,
    val steps: List<StepResult>,
)
