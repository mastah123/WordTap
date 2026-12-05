package com.wordtap.app.service

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** Yes/no prompts shown over other apps: "tap this?" during playback and "run this?" for voice commands. */
class ConfirmOverlay(private val context: Context) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var view: View? = null

    /** Returns true to tap, false to skip the step. Cancelling the caller removes the prompt. */
    suspend fun ask(word: String): Boolean = prompt("Tap \"$word\"?", "Tap", "Skip step")

    /** Returns true to run the macro, false to cancel. */
    suspend fun askRun(macroName: String): Boolean = prompt("Run \"$macroName\"?", "Run", "Cancel")

    private suspend fun prompt(title: String, yes: String, no: String): Boolean {
        try {
            return suspendCancellableCoroutine { cont ->
                show(title, yes, no) { answer -> if (cont.isActive) cont.resume(answer) }
            }
        } finally {
            hide()
        }
    }

    private fun show(title: String, yes: String, no: String, onAnswer: (Boolean) -> Unit) {
        hide()
        val card = OverlayUi.card(context)
        val heading = OverlayUi.label(context, 15f).apply {
            text = title
            typeface = Typeface.DEFAULT_BOLD
        }
        card.addView(heading)
        card.addView(
            OverlayUi.row(
                context,
                OverlayUi.button(context, yes) { onAnswer(true) },
                OverlayUi.button(context, no, OverlayUi.SECONDARY) { onAnswer(false) },
            ),
        )
        val width = minOf(OverlayUi.dp(context, 300), context.resources.displayMetrics.widthPixels - OverlayUi.dp(context, 16))
        val params = WindowManager.LayoutParams(
            width,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (context.resources.displayMetrics.widthPixels - width) / 2
            y = OverlayUi.dp(context, 120)
        }
        heading.setOnTouchListener(DragTouchListener(windowManager, card, params, OverlayUi.dp(context, 8), onTap = null))
        windowManager.addView(card, params)
        view = card
    }

    fun hide() {
        view?.let { runCatching { windowManager.removeView(it) } }
        view = null
    }
}
