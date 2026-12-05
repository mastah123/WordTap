package com.wordtap.app

import com.wordtap.app.data.MacroJson
import com.wordtap.app.model.Macro
import com.wordtap.app.model.MatchMode
import com.wordtap.app.model.Step
import org.junit.Assert.assertEquals
import org.junit.Test

class MacroJsonTest {
    @Test fun roundTripKeepsEverything() {
        val macros = listOf(
            Macro(
                id = "a1",
                name = "Auto report",
                steps = listOf(
                    Step("More options", MatchMode.PARTIAL, 3_000L),
                    Step("Report", MatchMode.EXACT),
                ),
            ),
        )
        assertEquals(macros, MacroJson.decode(MacroJson.encode(macros)))
    }

    @Test fun unknownModeFallsBackToExact() {
        val json = """{"version":1,"macros":[{"id":"x","name":"n","steps":[{"word":"w","mode":"BOGUS"}]}]}"""
        assertEquals(MatchMode.EXACT, MacroJson.decode(json).first().steps.first().mode)
    }

    @Test fun emptyListRoundTrips() =
        assertEquals(emptyList<Macro>(), MacroJson.decode(MacroJson.encode(emptyList())))
}
