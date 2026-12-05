package com.wordtap.app

import com.wordtap.app.engine.TextMatcher
import com.wordtap.app.model.MatchMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextMatcherTest {
    @Test fun exactIgnoresCaseAndWhitespace() =
        assertTrue(TextMatcher.matches("  Report ", "report", MatchMode.EXACT))

    @Test fun exactRejectsLongerText() =
        assertFalse(TextMatcher.matches("Report a problem", "Report", MatchMode.EXACT))

    @Test fun partialMatchesSubstring() =
        assertTrue(TextMatcher.matches("Report a problem", "report", MatchMode.PARTIAL))

    @Test fun nullAndBlankNeverMatch() {
        assertFalse(TextMatcher.matches(null, "Report", MatchMode.EXACT))
        assertFalse(TextMatcher.matches("Report", "  ", MatchMode.PARTIAL))
    }

    @Test fun positionNeverMatchesText() =
        assertFalse(TextMatcher.matches("Report", "Report", MatchMode.POSITION))
}
