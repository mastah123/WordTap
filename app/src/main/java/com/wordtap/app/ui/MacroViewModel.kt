package com.wordtap.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.wordtap.app.data.AppSettings
import com.wordtap.app.data.IconStore
import com.wordtap.app.data.MacroRepository
import com.wordtap.app.model.Macro
import com.wordtap.app.service.WordTapService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MacroViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = MacroRepository(app)
    private val icons = IconStore(app)
    private val settings = AppSettings(app)
    private val _macros = MutableStateFlow(repository.load())
    val macros: StateFlow<List<Macro>> = _macros.asStateFlow()

    fun save(macro: Macro) {
        repository.upsert(macro)
        reload()
        pruneIcons()
    }

    fun delete(id: String) {
        _macros.value.firstOrNull { it.id == id }?.steps?.forEach { icons.delete(it.id) }
        if (settings.quickMacroId == id) settings.quickMacroId = null
        repository.delete(id)
        reload()
    }

    /** Re-reads the file, because the accessibility service saves recorded macros on its own. */
    fun reload() {
        _macros.value = repository.load()
    }

    /** Removes icon images no step uses any more. Skipped while recording, as those icons are not saved yet. */
    private fun pruneIcons() {
        if (WordTapService.instance?.isRecording() == true) return
        icons.prune(_macros.value.flatMap { it.steps }.filter { it.hasIcon }.map { it.id }.toSet())
    }
}
