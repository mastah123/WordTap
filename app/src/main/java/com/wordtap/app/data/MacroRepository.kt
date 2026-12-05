package com.wordtap.app.data

import android.content.Context
import com.wordtap.app.model.Macro
import java.io.File

/** Stores macros as a JSON file in app-private storage. */
class MacroRepository(context: Context) {
    private val file = File(context.filesDir, "macros.json")

    fun load(): List<Macro> {
        if (!file.exists()) return emptyList()
        return try {
            MacroJson.decode(file.readText())
        } catch (e: Exception) {
            // Keep the unreadable file so nothing is lost, then start fresh.
            runCatching { file.copyTo(File(file.parentFile, "macros.json.bak"), overwrite = true) }
            emptyList()
        }
    }

    fun save(macros: List<Macro>) {
        val temp = File(file.parentFile, "macros.json.tmp")
        temp.writeText(MacroJson.encode(macros))
        if (!temp.renameTo(file)) {
            file.writeText(temp.readText())
            temp.delete()
        }
    }
}
