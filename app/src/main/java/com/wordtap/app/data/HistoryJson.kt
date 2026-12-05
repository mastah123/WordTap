package com.wordtap.app.data

import com.wordtap.app.model.RunOutcome
import com.wordtap.app.model.RunRecord
import com.wordtap.app.model.StepOutcome
import com.wordtap.app.model.StepResult
import org.json.JSONArray
import org.json.JSONObject

/** Converts run history to and from JSON text. Pure logic, no Android file access. */
object HistoryJson {

    fun encode(records: List<RunRecord>): String {
        val array = JSONArray()
        records.forEach { record ->
            val steps = JSONArray()
            record.steps.forEach { r ->
                steps.put(
                    JSONObject()
                        .put("round", r.round)
                        .put("index", r.index)
                        .put("word", r.word)
                        .put("outcome", r.outcome.name)
                        .put("scrolls", r.scrolls)
                        .put("millis", r.millis)
                        .put("via", r.via),
                )
            }
            array.put(
                JSONObject()
                    .put("id", record.id)
                    .put("macroName", record.macroName)
                    .put("startedAt", record.startedAt)
                    .put("durationMs", record.durationMs)
                    .put("outcome", record.outcome.name)
                    .put("message", record.message)
                    .put("rounds", record.rounds)
                    .put("steps", steps),
            )
        }
        return JSONObject().put("version", 1).put("runs", array).toString()
    }

    fun decode(text: String): List<RunRecord> {
        val array = JSONObject(text).optJSONArray("runs") ?: return emptyList()
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            val stepsArray = o.optJSONArray("steps") ?: JSONArray()
            RunRecord(
                id = o.getString("id"),
                macroName = o.getString("macroName"),
                startedAt = o.getLong("startedAt"),
                durationMs = o.optLong("durationMs", 0L),
                outcome = runCatching { RunOutcome.valueOf(o.getString("outcome")) }.getOrDefault(RunOutcome.STOPPED),
                message = o.optString("message", ""),
                rounds = o.optInt("rounds", 1),
                steps = (0 until stepsArray.length()).map { j ->
                    val s = stepsArray.getJSONObject(j)
                    StepResult(
                        round = s.optInt("round", 1),
                        index = s.optInt("index", j + 1),
                        word = s.optString("word", ""),
                        outcome = runCatching { StepOutcome.valueOf(s.getString("outcome")) }
                            .getOrDefault(StepOutcome.SKIPPED),
                        scrolls = s.optInt("scrolls", 0),
                        millis = s.optLong("millis", 0L),
                        via = s.optString("via", ""),
                    )
                },
            )
        }
    }
}
