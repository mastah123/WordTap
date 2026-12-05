package com.wordtap.app.data

import android.content.Context
import com.wordtap.app.model.Macro
import java.io.File

/**
 * Stores macros as a JSON file in app-private storage.
 * The app and the accessibility service both use this, so every call re-reads the file under one lock.
 */
class MacroRepository(context: Context) {
    private val file = File(context.filesDir, "macros.json")

    fun load(): List<Macro> = synchronized(LOCK) { read() }

    fun upsert(macro: Macro) = synchronized(LOCK) {
        val list = read()
        write(if (list.any { it.id == macro.id }) list.map { if (it.id == macro.id) macro else it } else list + macro)
    }

    fun delete(id: String) = synchronized(LOCK) { write(read().filterNot { it.id == id }) }

    private fun read(): List<Macro> {
        if (!file.exists()) return emptyList()
        return try {
            MacroJson.decode(file.readText())
        } catch (e: Exception) {
            // Keep the unreadable file so nothing is lost, then start fresh.
            runCatching { file.copyTo(File(file.parentFile, "macros.json.bak"), overwrite = true) }
            emptyList()
        }
    }

    private fun write(macros: List<Macro>) {
        val temp = File(file.parentFile, "macros.json.tmp")
        temp.writeText(MacroJson.encode(macros))
        if (!temp.renameTo(file)) {
            file.writeText(temp.readText())
            temp.delete()
        }
    }

    private companion object {
        val LOCK = Any()
    }
}
