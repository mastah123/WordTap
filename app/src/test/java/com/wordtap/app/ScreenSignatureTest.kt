package com.wordtap.app

import com.wordtap.app.engine.ScreenSignature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenSignatureTest {
    @Test fun identicalScreensAreFullySimilar() =
        assertEquals(1.0, ScreenSignature.similarity(setOf("a", "b"), setOf("a", "b")), 0.0001)

    @Test fun disjointScreensAreNotSimilar() =
        assertEquals(0.0, ScreenSignature.similarity(setOf("a"), setOf("b")), 0.0001)

    @Test fun twoEmptyScreensCountAsSame() =
        assertEquals(1.0, ScreenSignature.similarity(emptySet(), emptySet()), 0.0001)

    @Test fun containmentCountsPresentTexts() =
        assertEquals(0.5, ScreenSignature.containment(listOf("a", "b"), setOf("a", "x")), 0.0001)

    @Test fun emptyExpectationIsFullyContained() =
        assertEquals(1.0, ScreenSignature.containment(emptyList(), setOf("a")), 0.0001)

    @Test fun distinctiveKeepsOnlyNewTextsUpToLimit() {
        val result = ScreenSignature.distinctive(setOf("home"), setOf("home", "report", "spam", "other"), 2)
        assertEquals(listOf("report", "spam"), result)
    }

    @Test fun timesAndCountersLookDynamic() {
        assertTrue(ScreenSignature.looksDynamic("12:30"))
        assertTrue(ScreenSignature.looksDynamic("1500 likes"))
    }

    @Test fun plainWordsAreNotDynamic() {
        assertFalse(ScreenSignature.looksDynamic("Report"))
        assertFalse(ScreenSignature.looksDynamic("3 comments"))
    }
}
