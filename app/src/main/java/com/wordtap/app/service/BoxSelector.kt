package com.wordtap.app.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.RectF
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager

/** Full-screen overlay where the person drags a box around the target. A plain tap cancels. */
class BoxSelector(private val context: Context) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var view: View? = null

    fun show(onBox: (Rect) -> Unit, onCancel: () -> Unit) {
        hide()
        val boxView = BoxView(context) { rect ->
            hide()
            if (rect == null) onCancel() else onBox(rect)
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        )
        windowManager.addView(boxView, params)
        view = boxView
    }

    fun hide() {
        view?.let { runCatching { windowManager.removeView(it) } }
        view = null
    }

    private class BoxView(context: Context, private val onResult: (Rect?) -> Unit) : View(context) {
        private val minSize = (24 * resources.displayMetrics.density).toInt()
        private val dimPaint = Paint().apply { color = 0x66000000 }
        private val fillPaint = Paint().apply { color = 0x33FFFFFF }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFC107.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3 * resources.displayMetrics.density
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 15f, resources.displayMetrics)
        }
        private var downPoint: PointF? = null
        private var movePoint: PointF? = null

        override fun onDraw(canvas: Canvas) {
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dimPaint)
            canvas.drawText("Drag a box around the target. Tap to go back.", width / 2f, height * 0.12f, textPaint)
            val box = currentRect() ?: return
            val origin = IntArray(2)
            getLocationOnScreen(origin)
            val local = RectF(
                (box.left - origin[0]).toFloat(),
                (box.top - origin[1]).toFloat(),
                (box.right - origin[0]).toFloat(),
                (box.bottom - origin[1]).toFloat(),
            )
            canvas.drawRect(local, fillPaint)
            canvas.drawRect(local, strokePaint)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downPoint = PointF(event.rawX, event.rawY)
                    movePoint = downPoint
                    invalidate()
                }
                MotionEvent.ACTION_MOVE -> {
                    movePoint = PointF(event.rawX, event.rawY)
                    invalidate()
                }
                MotionEvent.ACTION_UP -> {
                    val box = currentRect()
                    val valid = box != null && box.width() >= minSize && box.height() >= minSize
                    post { onResult(if (valid) box else null) }
                }
                MotionEvent.ACTION_CANCEL -> post { onResult(null) }
            }
            return true
        }

        private fun currentRect(): Rect? {
            val a = downPoint ?: return null
            val b = movePoint ?: return null
            return Rect(minOf(a.x, b.x).toInt(), minOf(a.y, b.y).toInt(), maxOf(a.x, b.x).toInt(), maxOf(a.y, b.y).toInt())
        }
    }
}
