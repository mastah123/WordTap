package com.wordtap.app.service

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.graphics.Rect
import android.widget.Toast
import com.wordtap.app.data.IconStore
import com.wordtap.app.data.MacroRepository
import com.wordtap.app.engine.Engine
import com.wordtap.app.engine.IconMatcher
import com.wordtap.app.engine.RegionAnalyzer
import com.wordtap.app.engine.ScreenSignature
import com.wordtap.app.engine.Source
import com.wordtap.app.engine.Target
import com.wordtap.app.engine.toGray
import com.wordtap.app.engine.toRegion
import com.wordtap.app.model.Macro
import com.wordtap.app.model.MatchMode
import com.wordtap.app.model.Step
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Records a macro: draw a box, see what was detected, tap for real, verify the screen changed, repeat.
 * Boxes with no text are saved as an image to match (or as a position tap).
 * Pass [existing] to append steps to a saved macro.
 */
class RecordingController(
    private val service: AccessibilityService,
    private val scope: CoroutineScope,
    private val engine: Engine,
    private val repository: MacroRepository,
    private val macroName: String,
    private val existing: Macro?,
    private val onClosed: () -> Unit,
) : RecorderPanel.Actions {

    private class Recorded(val step: Step, val tapped: Boolean)

    private class Pending(
        val box: Rect,
        val label: String,
        val source: Source,
        var mode: MatchMode,
        var confirm: Boolean,
        val icon: Bitmap?,
        val iconUsable: Boolean,
    )

    private val panel = RecorderPanel(service, this)
    private val selector = BoxSelector(service)
    private val analyzer = RegionAnalyzer(engine)
    private val iconStore = IconStore(service.applicationContext)
    private val recorded = mutableListOf<Recorded>()
    private var pending: Pending? = null
    private var job: Job? = null
    private var closed = false

    fun start() {
        panel.show()
        panel.showIdle("Recording \"$macroName\". Open the screen you need, then tap Draw box.")
    }

    /** Stops recording without saving. */
    fun cancel() {
        discardIcons()
        close()
    }

    override fun onDraw() {
        selector.show(
            onBox = ::handleBox,
            onCancel = { panel.showIdle("Ready. Tap Draw box.") },
        )
    }

    private fun handleBox(box: Rect) {
        job = scope.launch {
            panel.hide()
            delay(HIDE_DELAY_MS)
            val detection = analyzer.analyze(box)
            val icon = detection.icon
            val noText = detection.source == Source.NONE
            val iconUsable = noText && icon != null && IconMatcher.hasEnoughContrast(icon.toGray())
            val mode = when {
                !noText -> MatchMode.EXACT
                iconUsable -> MatchMode.ICON
                else -> MatchMode.POSITION
            }
            pending = Pending(box, detection.label, detection.source, mode, false, icon, iconUsable)
            panel.show()
            renderPending()
        }
    }

    private fun renderPending() {
        val p = pending ?: return
        val message = when {
            p.source == Source.NONE && p.iconUsable ->
                "No text found. It will be saved as an icon image to match. Tap Match to use a position tap instead."
            p.source == Source.NONE ->
                "No text found and the image has too little contrast to match. It will be saved as a position tap."
            else -> {
                val how = if (p.source == Source.OCR) "read from the image" else "text on screen"
                val warning = if (ScreenSignature.looksDynamic(p.label)) {
                    "\nLooks like changing text (numbers). Partial match may be safer."
                } else {
                    ""
                }
                "Detected: \"${p.label}\" ($how)$warning"
            }
        }
        val modeLabel = when {
            p.source == Source.NONE && !p.iconUsable -> null
            p.mode == MatchMode.ICON -> "Match: Icon image"
            p.mode == MatchMode.POSITION -> "Match: Position"
            p.mode == MatchMode.EXACT -> "Match: Exact"
            else -> "Match: Partial"
        }
        panel.showPending(message, modeLabel, p.confirm)
    }

    override fun onToggleMode() {
        pending?.let {
            it.mode = when {
                it.source == Source.NONE ->
                    if (it.iconUsable && it.mode == MatchMode.POSITION) MatchMode.ICON else MatchMode.POSITION
                it.mode == MatchMode.EXACT -> MatchMode.PARTIAL
                else -> MatchMode.EXACT
            }
        }
        renderPending()
    }

    override fun onToggleConfirm() {
        pending?.let { it.confirm = !it.confirm }
        renderPending()
    }

    override fun onRedraw() {
        pending = null
        onDraw()
    }

    override fun onTap() = commit(tap = true)

    override fun onSaveOnly() = commit(tap = false)

    private fun commit(tap: Boolean) {
        val p = pending ?: return
        pending = null
        job = scope.launch {
            val spot = "${p.box.centerX()},${p.box.centerY()}"
            var step = Step(
                word = when {
                    p.source != Source.NONE -> p.label
                    p.mode == MatchMode.ICON -> "Icon at $spot"
                    else -> "Spot $spot"
                },
                mode = p.mode,
                confirmBeforeTap = p.confirm,
                region = p.box.toRegion(),
            )
            val icon = p.icon
            if (step.mode == MatchMode.ICON && icon != null) {
                iconStore.save(step.id, icon)
                step = step.copy(hasIcon = true)
            }
            val number = recorded.size + 1
            if (!tap) {
                recorded += Recorded(step, false)
                panel.showIdle("Step $number saved without tapping. Draw the next box.")
                return@launch
            }
            // Hide the panel so it can neither block the tap nor appear in screenshots.
            panel.hide()
            delay(HIDE_DELAY_MS)
            val before = withContext(Dispatchers.Default) { engine.nodes.visibleTexts() }
            val target = engine.targets.find(step) ?: Target(null, p.box)
            val tapped = engine.tapper.tap(target)
            val after = if (tapped) engine.awaitSettled() else before
            val changed = tapped && ScreenSignature.similarity(before, after) < CHANGE_THRESHOLD
            step = step.copy(
                verified = changed,
                afterSignature = if (changed) ScreenSignature.distinctive(before, after, MAX_SIGNATURE) else emptyList(),
            )
            recorded += Recorded(step, tapped)
            panel.show()
            panel.showIdle(
                when {
                    !tapped -> "Step $number saved, but the tap failed. Undo or redraw."
                    changed -> "Step $number saved \u2713 verified (the screen changed). Draw the next box."
                    else -> "Step $number saved, but the screen did not change. Check it, or tap Undo."
                },
            )
        }
    }

    override fun onUndo() {
        val last = recorded.removeLastOrNull()
        if (last == null) {
            panel.showIdle("Nothing to undo.")
            return
        }
        if (last.step.hasIcon) iconStore.delete(last.step.id)
        if (last.tapped) service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
        val extra = if (last.tapped) " Pressed Back." else ""
        panel.showIdle("Removed step ${recorded.size + 1}.$extra")
    }

    override fun onDone() {
        if (recorded.isEmpty()) {
            toast("No steps recorded")
            close()
            return
        }
        val base = existing ?: Macro(name = macroName, steps = emptyList())
        val macro = base.copy(steps = base.steps + recorded.map { it.step })
        repository.upsert(macro)
        toast("Saved \"${macro.name}\" (${recorded.size} new steps)")
        close()
    }

    override fun onCancel() {
        toast("Recording discarded")
        cancel()
    }

    private fun discardIcons() {
        recorded.filter { it.step.hasIcon }.forEach { iconStore.delete(it.step.id) }
    }

    private fun close() {
        if (closed) return
        closed = true
        job?.cancel()
        selector.hide()
        panel.hide()
        onClosed()
    }

    private fun toast(message: String) = Toast.makeText(service, message, Toast.LENGTH_SHORT).show()

    private companion object {
        const val HIDE_DELAY_MS = 250L
        const val CHANGE_THRESHOLD = 0.9
        const val MAX_SIGNATURE = 12
    }
}
