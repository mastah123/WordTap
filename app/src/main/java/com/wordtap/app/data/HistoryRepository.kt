package com.wordtap.app.data

import android.content.Context
import com.wordtap.app.model.RunRecord
import java.io.File

/** Keeps the most recent runs in a JSON file in app-private storage. */
class HistoryRepository(context: Context) {
    private val file = File(context.filesDir, "history.json")

    fun load(): List<RunRecord> = synchronized(LOCK) { read() }

    fun add(record: RunRecord) {
        synchronized(LOCK) {
            file.writeText(HistoryJson.encode((listOf(record) + read()).take(MAX_RUNS)))
        }
    }

    fun clear() {
        synchronized(LOCK) { file.delete() }
    }

    private fun read(): List<RunRecord> {
        if (!file.exists()) return emptyList()
        return runCatching { HistoryJson.decode(file.readText()) }.getOrDefault(emptyList())
    }

    private companion object {
        val LOCK = Any()
        const val MAX_RUNS = 50
    }
}
