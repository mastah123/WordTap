package com.wordtap.app.engine

import com.wordtap.app.model.MatchMode

object TextMatcher {
    fun matches(candidate: CharSequence?, target: String, mode: MatchMode): Boolean {
        val text = candidate?.toString()?.trim().orEmpty()
        val word = target.trim()
        if (text.isEmpty() || word.isEmpty()) return false
        return when (mode) {
            MatchMode.EXACT -> text.equals(word, ignoreCase = true)
            MatchMode.PARTIAL -> text.contains(word, ignoreCase = true)
            MatchMode.POSITION, MatchMode.ICON -> false
        }
    }
}
