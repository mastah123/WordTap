package com.wordtap.app.service

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** "Tap this?" prompt shown during playback for steps marked "ask before tapping". */
class ConfirmOverlay(private val context: Context) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var view: View? = null

    /** Returns true to tap, false to skip the step. Cancelling the caller removes the prompt. */
    suspend fun ask(word: String): Boolean {
        try {
            return suspendCancellableCoroutine { cont ->
                show(word) { answer -> if (cont.isActive) cont.resume(answer) }
            }
        } finally {
            hide()
        }
    }

    private fun show(word: String, onAnswer: (Boolean) -> Unit) {
        hide()
        val card = OverlayUi.card(context)
        val title = OverlayUi.label(context, 15f).apply {
            text = "Tap \"$word\"?"
            typeface = Typeface.DEFAULT_BOLD
        }
        card.addView(title)
        card.addView(
            OverlayUi.row(
                context,
                OverlayUi.button(context, "Tap") { onAnswer(true) },
                OverlayUi.button(context, "Skip step", OverlayUi.SECONDARY) { onAnswer(false) },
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
        title.setOnTouchListener(DragTouchListener(windowManager, card, params, OverlayUi.dp(context, 8), onTap = null))
        windowManager.addView(card, params)
        view = card
    }

    fun hide() {
        view?.let { runCatching { windowManager.removeView(it) } }
        view = null
    }
}
