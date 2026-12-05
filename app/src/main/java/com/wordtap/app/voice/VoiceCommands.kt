package com.wordtap.app.voice

import android.content.Context
import com.wordtap.app.data.MacroRepository
import com.wordtap.app.service.WordTapService

/** Turns heard speech into an action. Shared by push-to-talk and hands-free. */
object VoiceCommands {

    fun resolve(context: Context, alternatives: List<String>, wakeWord: String?): VoiceResult {
        val candidates = MacroRepository(context).load()
            .filter { it.voicePhrase.isNotBlank() }
            .map { VoiceCandidate(it.id, it.voicePhrase) }
        return VoiceMatcher.match(alternatives, candidates, wakeWord)
    }

    /** Does what the result asks. Returns a short message for the person, or an empty one to stay silent. */
    fun dispatch(context: Context, result: VoiceResult): String {
        if (result is VoiceResult.NotAddressed) return ""
        val service = WordTapService.instance ?: return "Enable the WordTap accessibility service first"
        return when (result) {
            is VoiceResult.Run -> {
                val macro = MacroRepository(context).load().firstOrNull { it.id == result.id }
                when {
                    macro == null -> "That macro no longer exists"
                    service.isRunning() || service.isRecording() -> "Finish the current run or recording first"
                    else -> {
                        service.runByVoice(macro)
                        "Heard \"${result.heard}\": ${macro.name}"
                    }
                }
            }
            VoiceResult.Stop -> {
                service.stopMacro()
                "Stopped"
            }
            is VoiceResult.Ambiguous -> "More than one macro matches \"${result.heard}\". Give them different phrases."
            is VoiceResult.NoMatch -> "No macro matches \"${result.heard}\""
            VoiceResult.NotAddressed -> ""
        }
    }
}
