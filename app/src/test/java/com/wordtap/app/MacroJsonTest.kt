package com.wordtap.app

import com.wordtap.app.data.MacroJson
import com.wordtap.app.model.Macro
import com.wordtap.app.model.MatchMode
import com.wordtap.app.model.NotFoundAction
import com.wordtap.app.model.Region
import com.wordtap.app.model.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MacroJsonTest {
    @Test fun roundTripKeepsEverything() {
        val macros = listOf(
            Macro(
                id = "a1",
                name = "Auto report",
                steps = listOf(
                    Step("More options", MatchMode.PARTIAL, 3_000L),
                    Step(
                        word = "Report",
                        mode = MatchMode.EXACT,
                        timeoutMs = 8_000L,
                        onNotFound = NotFoundAction.SKIP,
                        confirmBeforeTap = true,
                        verified = true,
                        afterSignature = listOf("spam", "harassment"),
                        region = Region(10, 20, 300, 400),
                    ),
                ),
            ),
        )
        assertEquals(macros, MacroJson.decode(MacroJson.encode(macros)))
    }

    @Test fun version1FilesStillLoadWithDefaults() {
        val json = """{"version":1,"macros":[{"id":"x","name":"n","steps":[{"word":"w","mode":"EXACT","timeoutMs":4000}]}]}"""
        val step = MacroJson.decode(json).first().steps.first()
        assertEquals(NotFoundAction.STOP, step.onNotFound)
        assertEquals(false, step.confirmBeforeTap)
        assertEquals(emptyList<String>(), step.afterSignature)
        assertNull(step.region)
    }

    @Test fun unknownModeFallsBackToExact() {
        val json = """{"version":1,"macros":[{"id":"x","name":"n","steps":[{"word":"w","mode":"BOGUS"}]}]}"""
        assertEquals(MatchMode.EXACT, MacroJson.decode(json).first().steps.first().mode)
    }

    @Test fun emptyListRoundTrips() =
        assertEquals(emptyList<Macro>(), MacroJson.decode(MacroJson.encode(emptyList())))
}
