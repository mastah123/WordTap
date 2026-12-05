package com.wordtap.app

import com.wordtap.app.voice.VoiceCandidate
import com.wordtap.app.voice.VoiceMatcher
import com.wordtap.app.voice.VoiceResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceMatcherTest {
    private val report = VoiceCandidate("report", "Auto Report")
    private val reply = VoiceCandidate("reply", "auto reply")

    @Test fun normalizeRemovesPunctuationAndCase() =
        assertEquals("auto report", VoiceMatcher.normalize("  Auto, REPORT! "))

    @Test fun exactPhraseRuns() =
        assertEquals(VoiceResult.Run("report", "auto report"), VoiceMatcher.match(listOf("auto report"), listOf(report), null))

    @Test fun wakeWordIsRequiredWhenSet() =
        assertEquals(VoiceResult.NotAddressed, VoiceMatcher.match(listOf("auto report"), listOf(report), "wordtap"))

    @Test fun wakeWordSpokenAsTwoWordsStillWorks() {
        val result = VoiceMatcher.match(listOf("word tap auto report"), listOf(report), "wordtap")
        assertTrue(result is VoiceResult.Run)
    }

    @Test fun heyBeforeTheWakeWordIsIgnored() {
        val result = VoiceMatcher.match(listOf("hey wordtap auto report"), listOf(report), "wordtap")
        assertTrue(result is VoiceResult.Run)
    }

    @Test fun wakeWordAloneIsNotACommand() =
        assertEquals(VoiceResult.NotAddressed, VoiceMatcher.match(listOf("wordtap"), listOf(report), "wordtap"))

    @Test fun smallRecognitionSlipIsForgiven() {
        val result = VoiceMatcher.match(listOf("auto reports"), listOf(report), null)
        assertTrue(result is VoiceResult.Run)
    }

    @Test fun shortPhrasesMustMatchExactly() {
        val result = VoiceMatcher.match(listOf("no"), listOf(VoiceCandidate("go", "go")), null)
        assertTrue(result is VoiceResult.NoMatch)
    }

    @Test fun closestPhraseWinsWhenClearlyBetter() {
        val result = VoiceMatcher.match(listOf("auto repli"), listOf(report, reply), null)
        assertEquals(VoiceResult.Run("reply", "auto repli"), result)
    }

    @Test fun identicalPhrasesAreAmbiguous() {
        val twin = VoiceCandidate("twin", "auto report")
        assertTrue(VoiceMatcher.match(listOf("auto report"), listOf(report, twin), null) is VoiceResult.Ambiguous)
    }

    @Test fun laterAlternativesAreTriedToo() {
        val result = VoiceMatcher.match(listOf("order sport", "auto report"), listOf(report), null)
        assertEquals(VoiceResult.Run("report", "auto report"), result)
    }

    @Test fun stopWorksWithTheWakeWord() =
        assertEquals(VoiceResult.Stop, VoiceMatcher.match(listOf("wordtap stop"), listOf(report), "wordtap"))

    @Test fun unknownPhraseIsNoMatch() {
        val result = VoiceMatcher.match(listOf("open the pod bay doors"), listOf(report), null)
        assertEquals(VoiceResult.NoMatch("open the pod bay doors"), result)
    }

    @Test fun distanceCountsSingleLetterChanges() {
        assertEquals(0, VoiceMatcher.distance("abc", "abc"))
        assertEquals(1, VoiceMatcher.distance("report", "reports"))
        assertEquals(3, VoiceMatcher.distance("kitten", "sitting"))
    }
}
