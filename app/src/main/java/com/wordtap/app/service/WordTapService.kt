package com.wordtap.app.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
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
    private lateinit var overlay: StopOverlay
    private lateinit var runner: MacroRunner

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlay = StopOverlay(this) { stopMacro() }
        runner = MacroRunner(this)
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = stopMacro()

    /** Returns false if a macro is already running or the macro has no steps. */
    fun runMacro(macro: Macro): Boolean {
        if (job?.isActive == true || macro.steps.isEmpty()) return false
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

    fun stopMacro() {
        job?.cancel()
        overlay.hide()
    }

    override fun onDestroy() {
        stopMacro()
        scope.cancel()
        instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        var instance: WordTapService? = null
            private set
    }
}
