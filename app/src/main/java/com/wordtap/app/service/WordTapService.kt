package com.wordtap.app.service

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import com.wordtap.app.data.AppSettings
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
import kotlinx.coroutines.withTimeoutOrNull

class WordTapService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    private var recording: RecordingController? = null
    private var lastVolumeDown = 0L
    private var confirmingVoice = false
    private lateinit var settings: AppSettings
    private lateinit var engine: Engine
    private lateinit var stopOverlay: StopOverlay
    private lateinit var launchOverlay: LaunchOverlay
    private lateinit var menuOverlay: MacroMenuOverlay
    private lateinit var confirmOverlay: ConfirmOverlay
    private lateinit var runner: MacroRunner

    override fun onServiceConnected() {
        super.onServiceConnected()
        settings = AppSettings(applicationContext)
        engine = Engine(this)
        val position = OverlayPosition(OverlayUi.dp(this, 16), OverlayUi.dp(this, 200))
        stopOverlay = StopOverlay(this, position) { stopMacro() }
        launchOverlay = LaunchOverlay(this, position, onTap = { onGoTapped() }, onLongPress = { showMenu() })
        menuOverlay = MacroMenuOverlay(this) { runMacro(it) }
        confirmOverlay = ConfirmOverlay(this)
        val history = HistoryRepository(applicationContext)
        val learning = LearningRepository(applicationContext)
        runner = MacroRunner(engine, confirmOverlay::ask, learning) { history.add(it) }
        instance = this
        refreshIdleButton()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() {
        stopMacro()
        recording?.cancel()
    }

    /** Volume-down twice stops a running macro. While one runs, the key is consumed so the volume stays put. */
    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_VOLUME_DOWN || !isRunning()) return false
        if (!::settings.isInitialized || !settings.volumeStop) return false
        if (event.action == KeyEvent.ACTION_DOWN) {
            val now = SystemClock.uptimeMillis()
            if (now - lastVolumeDown <= DOUBLE_PRESS_MS) {
                lastVolumeDown = 0L
                stopMacro()
                Toast.makeText(applicationContext, "Stopped", Toast.LENGTH_SHORT).show()
            } else {
                lastVolumeDown = now
            }
        }
        return true
    }

    fun isRunning(): Boolean = job?.isActive == true

    fun isRecording(): Boolean = recording != null

    /** Returns false if something is already running or recording, or the macro has no steps. */
    fun runMacro(macro: Macro): Boolean {
        if (isRunning() || recording != null || macro.steps.isEmpty()) return false
        launchOverlay.hide()
        menuOverlay.hide()
        stopOverlay.show()
        job = scope.launch {
            try {
                runner.run(macro)
            } finally {
                stopOverlay.hide()
                refreshIdleButton()
                Toast.makeText(applicationContext, RunStatus.state.value.label(), Toast.LENGTH_SHORT).show()
            }
        }
        return true
    }

    /** Starts a macro named by voice, after asking "Run this macro?" unless that is switched off. */
    fun runByVoice(macro: Macro) {
        if (!::settings.isInitialized || !settings.voiceConfirm) {
            runMacro(macro)
            return
        }
        if (confirmingVoice || isRunning() || recording != null) return
        confirmingVoice = true
        scope.launch {
            try {
                if (withTimeoutOrNull(VOICE_CONFIRM_MS) { confirmOverlay.askRun(macro.name) } == true) runMacro(macro)
            } finally {
                confirmingVoice = false
            }
        }
    }

    /** Starts the recording panel. Pass [existing] to append steps to a saved macro. */
    fun startRecording(name: String, existing: Macro?): Boolean {
        if (isRunning() || recording != null) return false
        launchOverlay.hide()
        menuOverlay.hide()
        val controller = RecordingController(
            service = this,
            scope = scope,
            engine = engine,
            repository = MacroRepository(applicationContext),
            macroName = name,
            existing = existing,
            onClosed = {
                recording = null
                refreshIdleButton()
            },
        )
        recording = controller
        controller.start()
        return true
    }

    fun stopMacro() {
        job?.cancel()
        if (::stopOverlay.isInitialized) stopOverlay.hide()
        if (::confirmOverlay.isInitialized) confirmOverlay.hide()
    }

    /** Shows or hides the idle GO button to match the setting and what is going on. */
    fun refreshIdleButton() {
        if (!::launchOverlay.isInitialized) return
        if (settings.idleButton && !isRunning() && recording == null) launchOverlay.show() else launchOverlay.hide()
        if (!settings.idleButton) menuOverlay.hide()
    }

    private fun onGoTapped() {
        if (QuickActions.quickMacro(this) != null) QuickActions.toggle(this) else showMenu()
    }

    private fun showMenu() {
        menuOverlay.show(MacroRepository(applicationContext).load())
    }

    override fun onDestroy() {
        stopMacro()
        recording?.cancel()
        if (::launchOverlay.isInitialized) launchOverlay.hide()
        if (::menuOverlay.isInitialized) menuOverlay.hide()
        scope.cancel()
        if (::engine.isInitialized) engine.close()
        instance = null
        super.onDestroy()
    }

    companion object {
        private const val DOUBLE_PRESS_MS = 800L
        private const val VOICE_CONFIRM_MS = 15_000L

        @Volatile
        var instance: WordTapService? = null
            private set
    }
}
