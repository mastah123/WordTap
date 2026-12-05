package com.wordtap.app.data

import com.wordtap.app.model.Macro
import java.util.Base64
import org.json.JSONObject

data class ExportData(val macros: List<Macro>, val icons: Map<String, ByteArray>)

/** The export file: macros plus their icon images. Pure logic, no Android file access. */
object ExportJson {
    private const val FORMAT = "wordtap-export"

    fun encode(macros: List<Macro>, icons: Map<String, ByteArray>): String {
        val iconObject = JSONObject()
        icons.forEach { (stepId, bytes) -> iconObject.put(stepId, Base64.getEncoder().encodeToString(bytes)) }
        val macrosArray = JSONObject(MacroJson.encode(macros)).getJSONArray("macros")
        return JSONObject()
            .put("format", FORMAT)
            .put("version", 1)
            .put("macros", macrosArray)
            .put("icons", iconObject)
            .toString()
    }

    /** Returns null if the text is not a WordTap export. */
    fun decode(text: String): ExportData? {
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return null
        if (root.optString("format") != FORMAT) return null
        val macros = runCatching { MacroJson.decode(root.toString()) }.getOrNull() ?: return null
        val icons = mutableMapOf<String, ByteArray>()
        root.optJSONObject("icons")?.let { obj ->
            obj.keys().forEach { stepId ->
                runCatching { icons[stepId] = Base64.getDecoder().decode(obj.getString(stepId)) }
            }
        }
        return ExportData(macros, icons)
    }
}
