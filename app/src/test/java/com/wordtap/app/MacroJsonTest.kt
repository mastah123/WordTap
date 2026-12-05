package com.wordtap.app

import com.wordtap.app.data.MacroJson
import com.wordtap.app.model.Macro
import com.wordtap.app.model.MatchMode
import com.wordtap.app.model.NotFoundAction
import com.wordtap.app.model.Region
import com.wordtap.app.model.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MacroJsonTest {
    @Test fun roundTripKeepsEverything() {
        val macros = listOf(
            Macro(
                id = "a1",
                name = "Auto report",
                repeatCount = 10,
                repeatDelayMs = 5_000L,
                voicePhrase = "auto report",
                steps = listOf(
                    Step("More options", MatchMode.PARTIAL, 3_000L),
                    Step("Icon at 5,6", MatchMode.ICON, region = Region(1, 2, 3, 4), hasIcon = true),
                    Step(
                        word = "Report",
                        mode = MatchMode.EXACT,
                        timeoutMs = 8_000L,
                        onNotFound = NotFoundAction.SKIP,
                        confirmBeforeTap = true,
                        verified = true,
                        afterSignature = listOf("spam", "harassment"),
                        region = Region(10, 20, 300, 400),
                        autoScroll = false,
                        maxScrolls = 7,
                    ),
                ),
            ),
        )
        assertEquals(macros, MacroJson.decode(MacroJson.encode(macros)))
    }

    @Test fun olderFilesLoadWithDefaults() {
        val json = """{"version":1,"macros":[{"id":"x","name":"n","steps":[{"word":"w","mode":"EXACT","timeoutMs":4000}]}]}"""
        val macro = MacroJson.decode(json).first()
        val step = macro.steps.first()
        assertEquals(NotFoundAction.STOP, step.onNotFound)
        assertEquals(false, step.confirmBeforeTap)
        assertEquals(emptyList<String>(), step.afterSignature)
        assertNull(step.region)
        assertTrue(step.autoScroll)
        assertEquals(15, step.maxScrolls)
        assertEquals(1, macro.repeatCount)
        assertEquals(2_000L, macro.repeatDelayMs)
        // Steps without an id get a stable one, so learned hints survive app restarts.
        assertEquals("legacy-x-0", step.id)
        assertEquals(step.id, MacroJson.decode(json).first().steps.first().id)
    }

    @Test fun unknownModeFallsBackToExact() {
        val json = """{"version":1,"macros":[{"id":"x","name":"n","steps":[{"word":"w","mode":"BOGUS"}]}]}"""
        assertEquals(MatchMode.EXACT, MacroJson.decode(json).first().steps.first().mode)
    }

    @Test fun emptyListRoundTrips() =
        assertEquals(emptyList<Macro>(), MacroJson.decode(MacroJson.encode(emptyList())))
}
