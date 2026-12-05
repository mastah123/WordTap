package com.wordtap.app.data

import android.content.Context
import com.wordtap.app.engine.LearningMath
import com.wordtap.app.model.PendingEntry
import com.wordtap.app.model.Profile
import com.wordtap.app.model.StepLearning
import com.wordtap.app.model.learningKey
import java.io.File

/** Learned hints on disk, plus the on/off switch. Every call re-reads the file, so the app and service stay in sync. */
class LearningRepository(context: Context) {
    private val file = File(context.filesDir, "learning.json")
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isPaused(): Boolean = prefs.getBoolean(KEY_PAUSED, false)

    fun setPaused(paused: Boolean) {
        prefs.edit().putBoolean(KEY_PAUSED, paused).apply()
    }

    fun loadAll(): Map<String, StepLearning> = synchronized(LOCK) { read() }

    /** Adds the observations of a finished run, keeping only the latest ones per step. */
    fun commit(entries: List<PendingEntry>) {
        synchronized(LOCK) {
            val map = read().toMutableMap()
            val now = System.currentTimeMillis()
            entries.forEach { entry ->
                val key = learningKey(entry.profile, entry.stepId)
                map[key] = LearningMath.merge(map[key], entry, now)
            }
            write(map)
        }
    }

    /** Records whether a hint worked. Two misses in a row drop what was learned. Returns the new state. */
    fun recordResult(profile: Profile, stepId: String, hit: Boolean): StepLearning? = synchronized(LOCK) {
        val map = read().toMutableMap()
        val key = learningKey(profile, stepId)
        val current = map[key] ?: return@synchronized null
        val updated = LearningMath.applyResult(current, hit, System.currentTimeMillis())
        map[key] = updated
        write(map)
        updated
    }

    fun resetSteps(stepIds: Set<String>) {
        synchronized(LOCK) { write(read().filterValues { it.stepId !in stepIds }) }
    }

    fun resetAll() {
        synchronized(LOCK) { file.delete() }
    }

    private fun read(): Map<String, StepLearning> {
        if (!file.exists()) return emptyMap()
        return runCatching { LearningJson.decode(file.readText()) }.getOrDefault(emptyMap())
    }

    private fun write(map: Map<String, StepLearning>) {
        file.writeText(LearningJson.encode(map))
    }

    private companion object {
        val LOCK = Any()
        const val PREFS = "wordtap_prefs"
        const val KEY_PAUSED = "learning_paused"
    }
}
