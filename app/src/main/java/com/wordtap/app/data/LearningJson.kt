package com.wordtap.app.data

import com.wordtap.app.model.Observation
import com.wordtap.app.model.Profile
import com.wordtap.app.model.Region
import com.wordtap.app.model.StepLearning
import com.wordtap.app.model.learningKey
import org.json.JSONArray
import org.json.JSONObject

/** Converts learned hints to and from JSON text. Pure logic, no Android file access. */
object LearningJson {

    fun encode(entries: Map<String, StepLearning>): String {
        val array = JSONArray()
        entries.values.forEach { l ->
            val observations = JSONArray()
            l.observations.forEach { o ->
                observations.put(
                    JSONObject()
                        .put("l", o.region.left)
                        .put("t", o.region.top)
                        .put("r", o.region.right)
                        .put("b", o.region.bottom)
                        .put("scrolls", o.scrolls)
                        .put("millis", o.findMillis)
                        .put("via", o.via),
                )
            }
            array.put(
                JSONObject()
                    .put("pkg", l.profile.pkg)
                    .put("w", l.profile.width)
                    .put("h", l.profile.height)
                    .put("fs", l.profile.fontScale.toDouble())
                    .put("stepId", l.stepId)
                    .put("misses", l.misses)
                    .put("updatedAt", l.updatedAt)
                    .put("observations", observations),
            )
        }
        return JSONObject().put("version", 1).put("entries", array).toString()
    }

    fun decode(text: String): Map<String, StepLearning> {
        val array = JSONObject(text).optJSONArray("entries") ?: return emptyMap()
        val result = LinkedHashMap<String, StepLearning>()
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            val profile = Profile(
                pkg = o.getString("pkg"),
                width = o.getInt("w"),
                height = o.getInt("h"),
                fontScale = o.optDouble("fs", 1.0).toFloat(),
            )
            val observationsArray = o.optJSONArray("observations") ?: JSONArray()
            val learning = StepLearning(
                profile = profile,
                stepId = o.getString("stepId"),
                observations = (0 until observationsArray.length()).map { j ->
                    val s = observationsArray.getJSONObject(j)
                    Observation(
                        region = Region(s.getInt("l"), s.getInt("t"), s.getInt("r"), s.getInt("b")),
                        scrolls = s.optInt("scrolls", 0),
                        findMillis = s.optLong("millis", 0L),
                        via = s.optString("via", ""),
                    )
                },
                misses = o.optInt("misses", 0),
                updatedAt = o.optLong("updatedAt", 0L),
            )
            result[learningKey(profile, learning.stepId)] = learning
        }
        return result
    }
}
