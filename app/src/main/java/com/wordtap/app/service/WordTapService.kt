package com.wordtap.app.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import com.wordtap.app.data.HistoryRepository
import com.wordtap.app.data.LearningRepository
import com.wordtap.app.data.MacroRepository
import com.wordtap.app.engine.Engine
import com.wordtap.app.engine.MacroRunner
import com.wordtap.app.engine.RunStatus
import com.wordtap.app.engine.label
import com.wordtap.app.model.Macro
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class WordTapService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    private var recording: RecordingController? = null
    private lateinit var engine: Engine
    private lateinit var overlay: StopOverlay
    private lateinit var confirmOverlay: ConfirmOverlay
    private lateinit var runner: MacroRunner

    override fun onServiceConnected() {
        super.onServiceConnected()
        engine = Engine(this)
        overlay = StopOverlay(this) { stopMacro() }
        confirmOverlay = ConfirmOverlay(this)
        val history = HistoryRepository(applicationContext)
        val learning = LearningRepository(applicationContext)
        runner = MacroRunner(engine, confirmOverlay::ask, learning) { history.add(it) }
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() {
        stopMacro()
        recording?.cancel()
    }

    /** Returns false if something is already running or recording, or the macro has no steps. */
    fun runMacro(macro: Macro): Boolean {
        if (job?.isActive == true || recording != null || macro.steps.isEmpty()) return false
        overlay.show()
        job = scope.launch {
            try {
                runner.run(macro)
            } finally {
                overlay.hide()
                Toast.makeText(applicationContext, RunStatus.state.value.label(), Toast.LENGTH_SHORT).show()
            }
        }
        return true
    }

    /** Starts the recording panel. Pass [existing] to append steps to a saved macro. */
    fun startRecording(name: String, existing: Macro?): Boolean {
        if (job?.isActive == true || recording != null) return false
        val controller = RecordingController(
            service = this,
            scope = scope,
            engine = engine,
            repository = MacroRepository(applicationContext),
            macroName = name,
            existing = existing,
            onClosed = { recording = null },
        )
        recording = controller
        controller.start()
        return true
    }

    fun stopMacro() {
        job?.cancel()
        if (::overlay.isInitialized) overlay.hide()
        if (::confirmOverlay.isInitialized) confirmOverlay.hide()
    }

    override fun onDestroy() {
        stopMacro()
        recording?.cancel()
        scope.cancel()
        if (::engine.isInitialized) engine.close()
        instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        var instance: WordTapService? = null
            private set
    }
}
