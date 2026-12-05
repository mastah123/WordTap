package com.wordtap.app.voice

data class VoiceCandidate(val id: String, val phrase: String)

sealed interface VoiceResult {
    /** One macro matched what was heard. */
    data class Run(val id: String, val heard: String) : VoiceResult

    data object Stop : VoiceResult

    /** Two or more macros match equally well. Nothing is run. */
    data class Ambiguous(val heard: String) : VoiceResult

    data class NoMatch(val heard: String) : VoiceResult

    /** The wake word was not said, so the speech is ignored. */
    data object NotAddressed : VoiceResult
}

/** Matches what the speech recognizer heard to a macro's voice phrase. Pure logic. */
object VoiceMatcher {
    private val FILLERS = setOf("hey", "ok", "okay")
    private val STOP_WORDS = setOf("stop", "stop macro", "stop it")

    /** Lowercase words separated by single spaces, with punctuation removed. */
    fun normalize(text: String): String =
        text.lowercase()
            .map { if (it.isLetterOrDigit()) it else ' ' }
            .joinToString("")
            .split(' ')
            .filter { it.isNotEmpty() }
            .joinToString(" ")

    /**
     * Compares each alternative the recognizer offered, best first. With a [wakeWord], speech that does not
     * start with it is ignored. A phrase must match exactly, or be very close and clearly better than the rest.
     */
    fun match(alternatives: List<String>, candidates: List<VoiceCandidate>, wakeWord: String?): VoiceResult {
        val phrases = candidates.map { it.id to normalize(it.phrase) }.filter { it.second.isNotEmpty() }
        var sawCommand = false
        for (alternative in alternatives) {
            var text = normalize(alternative)
            if (wakeWord != null) text = stripWakeWord(text, wakeWord) ?: continue
            if (text.isEmpty()) continue
            sawCommand = true

            val exact = phrases.filter { it.second == text }
            if (exact.size == 1) return VoiceResult.Run(exact[0].first, alternative)
            if (exact.size > 1) return VoiceResult.Ambiguous(alternative)
            if (text in STOP_WORDS) return VoiceResult.Stop

            val close = phrases
                .map { it to distance(text, it.second) }
                .filter { (phrase, d) -> d <= allowedDistance(phrase.second.length) }
                .sortedBy { it.second }
            if (close.isNotEmpty()) {
                val clearWinner = close.size == 1 || close[1].second > close[0].second
                return if (clearWinner) VoiceResult.Run(close[0].first.first, alternative) else VoiceResult.Ambiguous(alternative)
            }
        }
        val heard = alternatives.firstOrNull().orEmpty()
        return if (sawCommand || wakeWord == null) VoiceResult.NoMatch(heard) else VoiceResult.NotAddressed
    }

    /**
     * Removes a leading wake word (and "hey" or "ok") and returns what follows, or null if it was not said.
     * "word tap" and "wordtap" count the same.
     */
    fun stripWakeWord(normalized: String, wakeWord: String): String? {
        val target = normalize(wakeWord).replace(" ", "")
        if (target.isEmpty()) return null
        val words = normalized.split(' ').filter { it.isNotEmpty() }.toMutableList()
        while (words.isNotEmpty() && words.first() in FILLERS) words.removeAt(0)
        var spoken = ""
        for ((index, word) in words.withIndex()) {
            spoken += word
            if (spoken == target || (target.length >= 6 && distance(spoken, target) <= 1)) {
                return words.drop(index + 1).joinToString(" ")
            }
            if (spoken.length > target.length + 1) return null
        }
        return null
    }

    /** Short phrases must match exactly. Longer ones tolerate a small recognition slip. */
    private fun allowedDistance(length: Int): Int = when {
        length <= 5 -> 0
        length <= 10 -> 1
        else -> 2
    }

    /** Edit distance: the fewest single-letter changes that turn one text into the other. */
    fun distance(a: String, b: String): Int {
        if (a == b) return 0
        var previous = IntArray(b.length + 1) { it }
        var current = IntArray(b.length + 1)
        for (i in 1..a.length) {
            current[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = minOf(current[j - 1] + 1, previous[j] + 1, previous[j - 1] + cost)
            }
            val swap = previous
            previous = current
            current = swap
        }
        return previous[b.length]
    }
}
