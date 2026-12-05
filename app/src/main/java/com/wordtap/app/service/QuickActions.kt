package com.wordtap.app.service

import android.content.Context
import android.widget.Toast
import com.wordtap.app.data.AppSettings
import com.wordtap.app.data.MacroRepository
import com.wordtap.app.model.Macro

/** What the Quick Settings tile and the GO button do. */
object QuickActions {

    /** Stops a running macro, otherwise runs the quick-launch macro. */
    fun toggle(context: Context) {
        val app = context.applicationContext
        val service = WordTapService.instance
        if (service == null) {
            toast(app, "Enable the WordTap accessibility service first")
            return
        }
        if (service.isRunning()) {
            service.stopMacro()
            return
        }
        if (service.isRecording()) {
            toast(app, "Finish recording first")
            return
        }
        val macro = quickMacro(app)
        if (macro == null) {
            toast(app, "Choose a quick-launch macro in the macro editor")
            return
        }
        if (!service.runMacro(macro)) toast(app, "Could not start \"${macro.name}\"")
    }

    fun quickMacro(context: Context): Macro? {
        val id = AppSettings(context).quickMacroId ?: return null
        return MacroRepository(context).load().firstOrNull { it.id == id }
    }

    private fun toast(context: Context, message: String) =
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}
