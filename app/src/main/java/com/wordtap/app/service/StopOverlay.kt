package com.wordtap.app.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import com.wordtap.app.R

/** Floating, draggable STOP button drawn as an accessibility overlay (no extra permission needed). */
class StopOverlay(
    private val context: Context,
    private val position: OverlayPosition,
    private val onStop: () -> Unit,
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var button: TextView? = null

    fun show() {
        if (button != null) return
        val size = OverlayUi.dp(context, SIZE_DP)
        val params = WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = position.x
            y = position.y
        }
        val view = TextView(context).apply {
            text = context.getString(R.string.stop_button_label)
            contentDescription = context.getString(R.string.stop_button_description)
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            alpha = 0.85f
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(OverlayUi.DANGER)
            }
        }
        view.setOnTouchListener(
            DragTouchListener(
                windowManager, view, params, OverlayUi.dp(context, 8),
                onTap = { onStop() },
                onMoved = { x, y ->
                    position.x = x
                    position.y = y
                },
            ),
        )
        windowManager.addView(view, params)
        button = view
    }

    fun hide() {
        button?.let { runCatching { windowManager.removeView(it) } }
        button = null
    }

    private companion object {
        const val SIZE_DP = 64
    }
}
