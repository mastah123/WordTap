package com.wordtap.app.service

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/** Small helpers for the views WordTap draws over other apps. */
object OverlayUi {
    val PRIMARY = 0xFF1565C0.toInt()
    val SECONDARY = 0xFF616161.toInt()
    val SUCCESS = 0xFF2E7D32.toInt()
    val DANGER = 0xFFD32F2F.toInt()

    fun dp(context: Context, value: Int): Int = (value * context.resources.displayMetrics.density).toInt()

    fun button(context: Context, label: String, color: Int = PRIMARY, onClick: () -> Unit): TextView =
        TextView(context).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(context, 6), dp(context, 10), dp(context, 6), dp(context, 10))
            background = GradientDrawable().apply {
                cornerRadius = dp(context, 18).toFloat()
                setColor(color)
            }
            setOnClickListener { onClick() }
        }

    /** A horizontal row that gives each view the same width. */
    fun row(context: Context, vararg views: View): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        val margin = dp(context, 3)
        views.forEach { view ->
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            params.setMargins(margin, margin, margin, margin)
            addView(view, params)
        }
    }

    fun card(context: Context): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val pad = dp(context, 10)
        setPadding(pad, pad, pad, pad)
        background = GradientDrawable().apply {
            cornerRadius = dp(context, 16).toFloat()
            setColor(0xEE212121.toInt())
        }
    }

    fun label(context: Context, size: Float = 14f): TextView = TextView(context).apply {
        setTextColor(Color.WHITE)
        textSize = size
        val pad = dp(context, 4)
        setPadding(pad, pad, pad, pad)
    }
}
