package com.wordtap.app.service

import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import kotlin.math.abs

/** Lets a floating window be dragged by a handle view. A touch without movement counts as a tap. */
class DragTouchListener(
    private val windowManager: WindowManager,
    private val root: View,
    private val params: WindowManager.LayoutParams,
    private val slopPx: Int,
    private val onTap: (() -> Unit)?,
) : View.OnTouchListener {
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
                if (abs(dx) > slopPx || abs(dy) > slopPx) moved = true
                if (moved) {
                    params.x = startX + dx
                    params.y = startY + dy
                    windowManager.updateViewLayout(root, params)
                }
            }
            MotionEvent.ACTION_UP -> if (!moved) root.post { onTap?.invoke() }
        }
        return true
    }
}
