package com.wordtap.app.data

import android.content.Context

/** Export and import of all macros, including their icon images. */
class MacroTransfer(context: Context) {
    private val macros = MacroRepository(context)
    private val icons = IconStore(context)

    fun exportText(): String {
        val all = macros.load()
        val images = all.flatMap { it.steps }
            .filter { it.hasIcon }
            .mapNotNull { step -> icons.loadBytes(step.id)?.let { step.id to it } }
            .toMap()
        return ExportJson.encode(all, images)
    }

    fun parse(text: String): ExportData? = ExportJson.decode(text)

    /** Adds the macros (never overwriting). Returns how many were added. */
    fun import(data: ExportData): Int {
        val result = MacroImport.resolve(macros.load(), data)
        result.icons.forEach { (stepId, bytes) -> icons.saveBytes(stepId, bytes) }
        result.macros.forEach { macros.upsert(it) }
        return result.macros.size
    }
}
