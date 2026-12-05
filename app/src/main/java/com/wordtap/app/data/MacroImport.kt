package com.wordtap.app.data

import com.wordtap.app.model.Macro
import com.wordtap.app.model.MatchMode
import java.util.UUID

data class ImportResult(val macros: List<Macro>, val icons: Map<String, ByteArray>)

/** Turns an untrusted export into macros that are safe to add next to the existing ones. */
object MacroImport {
    private val SAFE_ID = Regex("[A-Za-z0-9_-]{1,100}")
    private const val MAX_MACROS = 200
    private const val MAX_STEPS = 200
    private const val MAX_ICON_BYTES = 1_000_000

    /**
     * Ids that are unsafe or already used get fresh ones (and a renamed macro), so nothing is overwritten.
     * Numbers are clamped to the same limits the editor enforces.
     */
    fun resolve(
        existing: List<Macro>,
        data: ExportData,
        newId: () -> String = { UUID.randomUUID().toString() },
    ): ImportResult {
        val usedMacroIds = existing.map { it.id }.toMutableSet()
        val usedStepIds = existing.flatMap { macro -> macro.steps.map { it.id } }.toMutableSet()
        val macros = mutableListOf<Macro>()
        val icons = mutableMapOf<String, ByteArray>()

        for (macro in data.macros.take(MAX_MACROS)) {
            var macroId = macro.id
            var renamed = false
            if (!SAFE_ID.matches(macroId) || macroId in usedMacroIds) {
                macroId = newId()
                renamed = true
            }
            usedMacroIds.add(macroId)

            val steps = macro.steps.take(MAX_STEPS).map { step ->
                var stepId = step.id
                if (!SAFE_ID.matches(stepId) || stepId in usedStepIds) stepId = newId()
                usedStepIds.add(stepId)
                val bytes = data.icons[step.id]?.takeIf { it.isNotEmpty() && it.size <= MAX_ICON_BYTES }
                val hasIcon = step.hasIcon && bytes != null
                if (hasIcon && bytes != null) icons[stepId] = bytes
                val mode = when {
                    step.mode == MatchMode.ICON && !hasIcon ->
                        if (step.region != null) MatchMode.POSITION else MatchMode.EXACT
                    step.mode == MatchMode.POSITION && step.region == null -> MatchMode.EXACT
                    else -> step.mode
                }
                step.copy(
                    id = stepId,
                    hasIcon = hasIcon,
                    mode = mode,
                    timeoutMs = step.timeoutMs.coerceIn(1_000L, 120_000L),
                    maxScrolls = step.maxScrolls.coerceIn(1, 50),
                )
            }
            macros.add(
                macro.copy(
                    id = macroId,
                    name = if (renamed) "${macro.name} (imported)" else macro.name,
                    steps = steps,
                    repeatCount = macro.repeatCount.coerceIn(1, 999),
                    repeatDelayMs = macro.repeatDelayMs.coerceIn(0L, 3_600_000L),
                    voicePhrase = macro.voicePhrase.take(60),
                ),
            )
        }
        return ImportResult(macros, icons)
    }
}
