package com.wordtap.app

import com.wordtap.app.data.HistoryJson
import com.wordtap.app.model.RunOutcome
import com.wordtap.app.model.RunRecord
import com.wordtap.app.model.StepOutcome
import com.wordtap.app.model.StepResult
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryJsonTest {
    @Test fun roundTripKeepsRunsAndSteps() {
        val runs = listOf(
            RunRecord(
                id = "r1",
                macroName = "Auto report",
                startedAt = 1_700_000_000_000L,
                durationMs = 12_345L,
                outcome = RunOutcome.FAILED,
                message = "\"Report\" not found after 15 scrolls",
                rounds = 2,
                steps = listOf(
                    StepResult(1, 1, "More options", StepOutcome.TAPPED, 0, 800L, "accessibility"),
                    StepResult(1, 2, "Report", StepOutcome.NOT_FOUND, 15, 9_000L, ""),
                ),
            ),
        )
        assertEquals(runs, HistoryJson.decode(HistoryJson.encode(runs)))
    }

    @Test fun emptyHistoryRoundTrips() =
        assertEquals(emptyList<RunRecord>(), HistoryJson.decode(HistoryJson.encode(emptyList())))

    @Test fun unknownOutcomeDoesNotCrash() {
        val json = """{"version":1,"runs":[{"id":"a","macroName":"m","startedAt":1,"outcome":"BOGUS","steps":[]}]}"""
        assertEquals(RunOutcome.STOPPED, HistoryJson.decode(json).first().outcome)
    }
}
