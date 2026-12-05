package com.wordtap.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.wordtap.app.data.MacroRepository
import com.wordtap.app.model.Macro
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MacroViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = MacroRepository(app)
    private val _macros = MutableStateFlow(repository.load())
    val macros: StateFlow<List<Macro>> = _macros.asStateFlow()

    fun save(macro: Macro) {
        repository.upsert(macro)
        reload()
    }

    fun delete(id: String) {
        repository.delete(id)
        reload()
    }

    /** Re-reads the file, because the accessibility service saves recorded macros on its own. */
    fun reload() {
        _macros.value = repository.load()
    }
}
