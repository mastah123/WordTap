package com.wordtap.app.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import com.wordtap.app.R
import kotlin.math.abs

/** Floating, draggable STOP button drawn as an accessibility overlay (no extra permission needed). */
class StopOverlay(private val context: Context, private val onStop: () -> Unit) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var button: TextView? = null

    fun show() {
        if (button != null) return
        val density = context.resources.displayMetrics.density
        val size = (SIZE_DP * density).toInt()
        val params = WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (16 * density).toInt()
            y = (200 * density).toInt()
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
                setColor(Color.parseColor("#D32F2F"))
            }
        }
        view.setOnTouchListener(DragOrTapListener(params))
        windowManager.addView(view, params)
        button = view
    }

    fun hide() {
        button?.let { runCatching { windowManager.removeView(it) } }
        button = null
    }

    private inner class DragOrTapListener(private val params: WindowManager.LayoutParams) : View.OnTouchListener {
        private val slop = (8 * context.resources.displayMetrics.density).toInt()
        private var startX = 0
        private var startY = 0
        private var touchX = 0f
        private var touchY = 0f
        private var moved = false

        override fun onTouch(v: View, event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > slop || abs(dy) > slop) moved = true
                    if (moved) {
                        params.x = startX + dx
                        params.y = startY + dy
                        windowManager.updateViewLayout(v, params)
                    }
                }
                MotionEvent.ACTION_UP -> if (!moved) v.post { onStop() }
            }
            return true
        }
    }

    private companion object {
        const val SIZE_DP = 64
    }
}
