package com.wordtap.app.data

import com.wordtap.app.model.Macro
import com.wordtap.app.model.MatchMode
import com.wordtap.app.model.NotFoundAction
import com.wordtap.app.model.Region
import com.wordtap.app.model.Step
import org.json.JSONArray
import org.json.JSONObject

/** Converts macros to and from JSON text. Pure logic, no Android file access. */
object MacroJson {
    private const val DEFAULT_TIMEOUT_MS = 5_000L
    private const val DEFAULT_MAX_SCROLLS = 15
    private const val DEFAULT_REPEAT_DELAY_MS = 2_000L

    fun encode(macros: List<Macro>): String {
        val array = JSONArray()
        macros.forEach { macro ->
            val steps = JSONArray()
            macro.steps.forEach { steps.put(encodeStep(it)) }
            array.put(
                JSONObject()
                    .put("id", macro.id)
                    .put("name", macro.name)
                    .put("repeatCount", macro.repeatCount)
                    .put("repeatDelayMs", macro.repeatDelayMs)
                    .put("voicePhrase", macro.voicePhrase)
                    .put("steps", steps),
            )
        }
        return JSONObject().put("version", 6).put("macros", array).toString()
    }

    private fun encodeStep(step: Step): JSONObject {
        val obj = JSONObject()
            .put("word", step.word)
            .put("mode", step.mode.name)
            .put("timeoutMs", step.timeoutMs)
            .put("onNotFound", step.onNotFound.name)
            .put("confirmBeforeTap", step.confirmBeforeTap)
            .put("verified", step.verified)
            .put("afterSignature", JSONArray(step.afterSignature))
            .put("autoScroll", step.autoScroll)
            .put("maxScrolls", step.maxScrolls)
            .put("hasIcon", step.hasIcon)
            .put("id", step.id)
        step.region?.let {
            obj.put("region", JSONArray(listOf(it.left, it.top, it.right, it.bottom)))
        }
        return obj
    }

    fun decode(text: String): List<Macro> {
        val array = JSONObject(text).optJSONArray("macros") ?: return emptyList()
        return (0 until array.length()).map { i ->
            val obj = array.getJSONObject(i)
            val stepsArray = obj.optJSONArray("steps") ?: JSONArray()
            Macro(
                id = obj.getString("id"),
                name = obj.getString("name"),
                steps = (0 until stepsArray.length()).map { j -> decodeStep(stepsArray.getJSONObject(j), obj.getString("id"), j) },
                repeatCount = obj.optInt("repeatCount", 1),
                repeatDelayMs = obj.optLong("repeatDelayMs", DEFAULT_REPEAT_DELAY_MS),
                voicePhrase = obj.optString("voicePhrase", ""),
            )
        }
    }

    private fun decodeStep(s: JSONObject, macroId: String, index: Int): Step {
        val after = s.optJSONArray("afterSignature")
        return Step(
            word = s.getString("word"),
            mode = runCatching { MatchMode.valueOf(s.getString("mode")) }.getOrDefault(MatchMode.EXACT),
            timeoutMs = s.optLong("timeoutMs", DEFAULT_TIMEOUT_MS),
            onNotFound = runCatching { NotFoundAction.valueOf(s.getString("onNotFound")) }
                .getOrDefault(NotFoundAction.STOP),
            confirmBeforeTap = s.optBoolean("confirmBeforeTap", false),
            verified = s.optBoolean("verified", false),
            afterSignature = after?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList(),
            region = s.optJSONArray("region")?.takeIf { it.length() == 4 }
                ?.let { Region(it.getInt(0), it.getInt(1), it.getInt(2), it.getInt(3)) },
            autoScroll = s.optBoolean("autoScroll", true),
            maxScrolls = s.optInt("maxScrolls", DEFAULT_MAX_SCROLLS),
            hasIcon = s.optBoolean("hasIcon", false),
            // Older files had no step ids: derive a stable one so learned hints survive restarts.
            id = s.optString("id").ifBlank { "legacy-$macroId-$index" },
        )
    }
}
