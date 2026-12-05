package com.wordtap.app.service

import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import kotlin.math.abs

/**
 * Lets a floating window be dragged by a handle view. A touch without movement counts as a tap,
 * or as a long press if it is held (when [onLongPress] is given).
 */
class DragTouchListener(
    private val windowManager: WindowManager,
    private val root: View,
    private val params: WindowManager.LayoutParams,
    private val slopPx: Int,
    private val onTap: (() -> Unit)?,
    private val onLongPress: (() -> Unit)? = null,
    private val onMoved: ((Int, Int) -> Unit)? = null,
) : View.OnTouchListener {
    private var startX = 0
    private var startY = 0
    private var touchX = 0f
    private var touchY = 0f
    private var moved = false
    private var longPressed = false

    private val longPress = Runnable {
        if (!moved) {
            longPressed = true
            onLongPress?.invoke()
        }
    }

    override fun onTouch(v: View, event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                startX = params.x
                startY = params.y
                touchX = event.rawX
                touchY = event.rawY
                moved = false
                longPressed = false
                if (onLongPress != null) root.postDelayed(longPress, LONG_PRESS_MS)
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - touchX).toInt()
                val dy = (event.rawY - touchY).toInt()
                if (abs(dx) > slopPx || abs(dy) > slopPx) moved = true
                if (moved) {
                    root.removeCallbacks(longPress)
                    params.x = startX + dx
                    params.y = startY + dy
                    windowManager.updateViewLayout(root, params)
                    onMoved?.invoke(params.x, params.y)
                }
            }
            MotionEvent.ACTION_UP -> {
                root.removeCallbacks(longPress)
                if (!moved && !longPressed) root.post { onTap?.invoke() }
            }
            MotionEvent.ACTION_CANCEL -> root.removeCallbacks(longPress)
        }
        return true
    }

    private companion object {
        const val LONG_PRESS_MS = 550L
    }
}
