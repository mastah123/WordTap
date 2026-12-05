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

    fun save(macro: Macro) = update { list ->
        if (list.any { it.id == macro.id }) list.map { if (it.id == macro.id) macro else it } else list + macro
    }

    fun delete(id: String) = update { list -> list.filterNot { it.id == id } }

    private fun update(transform: (List<Macro>) -> List<Macro>) {
        val updated = transform(_macros.value)
        _macros.value = updated
        repository.save(updated)
    }
}
