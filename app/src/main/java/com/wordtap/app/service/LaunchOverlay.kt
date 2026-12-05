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

/** The idle floating GO button: tap runs the quick-launch macro, long-press opens the macro menu. */
class LaunchOverlay(
    private val context: Context,
    private val position: OverlayPosition,
    private val onTap: () -> Unit,
    private val onLongPress: () -> Unit,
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
            text = context.getString(R.string.go_button_label)
            contentDescription = context.getString(R.string.go_button_description)
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            alpha = 0.7f
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(OverlayUi.PRIMARY)
            }
        }
        view.setOnTouchListener(
            DragTouchListener(
                windowManager, view, params, OverlayUi.dp(context, 8),
                onTap = onTap,
                onLongPress = onLongPress,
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
        const val SIZE_DP = 52
    }
}
