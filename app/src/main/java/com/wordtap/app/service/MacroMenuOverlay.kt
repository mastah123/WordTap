package com.wordtap.app.service

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import com.wordtap.app.model.Macro

/** A small list of saved macros shown over other apps (opened by long-pressing the GO button). */
class MacroMenuOverlay(private val context: Context, private val onPick: (Macro) -> Unit) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var view: View? = null

    fun show(macros: List<Macro>) {
        hide()
        val margin = OverlayUi.dp(context, 3)
        val card = OverlayUi.card(context)
        card.addView(
            OverlayUi.label(context, 15f).apply {
                text = "Run a macro"
                typeface = Typeface.DEFAULT_BOLD
            },
        )

        val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        if (macros.isEmpty()) {
            list.addView(OverlayUi.label(context).apply { text = "No macros yet. Record one in WordTap." })
        }
        macros.forEach { macro ->
            val button = OverlayUi.button(context, macro.name) {
                hide()
                onPick(macro)
            }
            button.maxLines = 1
            button.ellipsize = TextUtils.TruncateAt.END
            list.addView(
                button,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { setMargins(margin, margin, margin, margin) },
            )
        }
        val metrics = context.resources.displayMetrics
        val rows = maxOf(macros.size, 1)
        val listHeight = minOf(rows * OverlayUi.dp(context, ROW_DP), metrics.heightPixels / 2)
        card.addView(
            ScrollView(context).apply { addView(list) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, listHeight),
        )
        card.addView(
            OverlayUi.button(context, "Close", OverlayUi.SECONDARY) { hide() },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { setMargins(margin, margin, margin, margin) },
        )

        val width = minOf(OverlayUi.dp(context, 300), metrics.widthPixels - OverlayUi.dp(context, 32))
        val params = WindowManager.LayoutParams(
            width,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.CENTER }
        windowManager.addView(card, params)
        view = card
    }

    fun hide() {
        view?.let { runCatching { windowManager.removeView(it) } }
        view = null
    }

    private companion object {
        const val ROW_DP = 46
    }
}
