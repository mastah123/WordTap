package com.wordtap.app.model

import java.util.UUID

/** EXACT: whole text equals the word. PARTIAL: text contains it. POSITION: tap the recorded box. ICON: match the saved image. */
enum class MatchMode { EXACT, PARTIAL, POSITION, ICON }

enum class NotFoundAction { STOP, SKIP }

/** A screen rectangle in pixels. Kept free of Android types so it can be unit tested. */
data class Region(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

data class Step(
    val word: String,
    val mode: MatchMode = MatchMode.EXACT,
    val timeoutMs: Long = 5_000L,
    val onNotFound: NotFoundAction = NotFoundAction.STOP,
    val confirmBeforeTap: Boolean = false,
    /** True when a real tap during recording changed the screen. */
    val verified: Boolean = false,
    /** Texts expected on screen after this step's tap (lowercase). */
    val afterSignature: List<String> = emptyList(),
    /** The box drawn during recording. Used as a hint when several matches exist. */
    val region: Region? = null,
    /** Scroll the screen to look for the word when it is not visible. */
    val autoScroll: Boolean = true,
    /** Scroll limit per search (down, then back up). */
    val maxScrolls: Int = 15,
    /** True when an image of the target is saved for ICON matching. */
    val hasIcon: Boolean = false,
    /** Stable identity, used to attach learned hints and the icon image to this step. */
    val id: String = UUID.randomUUID().toString(),
)

data class Macro(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val steps: List<Step>,
    val repeatCount: Int = 1,
    val repeatDelayMs: Long = 2_000L,
    /** Words that start this macro by voice, for example "auto report". Empty = no voice trigger. */
    val voicePhrase: String = "",
)
