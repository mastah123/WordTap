package com.wordtap.app.service

import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout

/** The floating control panel shown while recording. Drag it by its text to move it off the target. */
class RecorderPanel(private val context: Context, private val actions: Actions) {

    interface Actions {
        fun onDraw()
        fun onUndo()
        fun onDone()
        fun onCancel()
        fun onTap()
        fun onSaveOnly()
        fun onRedraw()
        fun onToggleMode()
        fun onToggleConfirm()
    }

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val status = OverlayUi.label(context)
    private val modeButton = OverlayUi.button(context, "", OverlayUi.SECONDARY) { actions.onToggleMode() }
    private val confirmButton = OverlayUi.button(context, "", OverlayUi.SECONDARY) { actions.onToggleConfirm() }
    private val mainRow: LinearLayout = OverlayUi.row(
        context,
        OverlayUi.button(context, "Draw box") { actions.onDraw() },
        OverlayUi.button(context, "Undo", OverlayUi.SECONDARY) { actions.onUndo() },
        OverlayUi.button(context, "Done", OverlayUi.SUCCESS) { actions.onDone() },
        OverlayUi.button(context, "Cancel", OverlayUi.DANGER) { actions.onCancel() },
    )
    private val pendingRow: LinearLayout = OverlayUi.row(
        context,
        OverlayUi.button(context, "Tap") { actions.onTap() },
        OverlayUi.button(context, "Save only", OverlayUi.SECONDARY) { actions.onSaveOnly() },
        OverlayUi.button(context, "Redraw", OverlayUi.SECONDARY) { actions.onRedraw() },
    )
    private val optionsRow: LinearLayout = OverlayUi.row(context, modeButton, confirmButton)
    private val root: LinearLayout = OverlayUi.card(context).apply {
        addView(status)
        addView(mainRow)
        addView(pendingRow)
        addView(optionsRow)
    }
    private val params: WindowManager.LayoutParams
    private var attached = false

    init {
        val screenWidth = context.resources.displayMetrics.widthPixels
        val width = minOf(OverlayUi.dp(context, 340), screenWidth - OverlayUi.dp(context, 16))
        params = WindowManager.LayoutParams(
            width,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (screenWidth - width) / 2
            y = OverlayUi.dp(context, 60)
        }
        status.setOnTouchListener(DragTouchListener(windowManager, root, params, OverlayUi.dp(context, 8), onTap = null))
    }

    fun show() {
        if (attached) return
        windowManager.addView(root, params)
        attached = true
    }

    fun hide() {
        if (!attached) return
        runCatching { windowManager.removeView(root) }
        attached = false
    }

    fun showIdle(message: String) {
        status.text = message
        mainRow.visibility = View.VISIBLE
        pendingRow.visibility = View.GONE
        optionsRow.visibility = View.GONE
    }

    fun showPending(message: String, modeLabel: String?, confirmOn: Boolean) {
        status.text = message
        mainRow.visibility = View.GONE
        pendingRow.visibility = View.VISIBLE
        optionsRow.visibility = View.VISIBLE
        modeButton.visibility = if (modeLabel == null) View.GONE else View.VISIBLE
        modeButton.text = modeLabel.orEmpty()
        confirmButton.text = if (confirmOn) "Ask before tap: ON" else "Ask before tap: OFF"
    }
}
