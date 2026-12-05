package com.wordtap.app

import com.wordtap.app.data.ExportData
import com.wordtap.app.data.MacroImport
import com.wordtap.app.model.Macro
import com.wordtap.app.model.MatchMode
import com.wordtap.app.model.Region
import com.wordtap.app.model.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MacroImportTest {
    private fun counter(): () -> String {
        var n = 0
        return { "new-${++n}" }
    }

    @Test fun freshIdsAreKept() {
        val data = ExportData(listOf(Macro(id = "m1", name = "A", steps = listOf(Step("x", id = "s1")))), emptyMap())
        val result = MacroImport.resolve(emptyList(), data, counter())
        assertEquals("m1", result.macros.single().id)
        assertEquals("A", result.macros.single().name)
        assertEquals("s1", result.macros.single().steps.single().id)
    }

    @Test fun collidingIdsGetNewOnesAndANameSuffix() {
        val existing = listOf(Macro(id = "m1", name = "A", steps = listOf(Step("x", id = "s1"))))
        val incoming = ExportData(
            listOf(
                Macro(
                    id = "m1",
                    name = "A",
                    steps = listOf(Step("x", MatchMode.ICON, region = Region(1, 2, 3, 4), hasIcon = true, id = "s1")),
                ),
            ),
            mapOf("s1" to byteArrayOf(9, 9)),
        )
        val result = MacroImport.resolve(existing, incoming, counter())
        val macro = result.macros.single()
        assertEquals("new-1", macro.id)
        assertEquals("A (imported)", macro.name)
        assertEquals("new-2", macro.steps.single().id)
        assertTrue(result.icons.containsKey("new-2"))
    }

    @Test fun unsafeIdsAreReplaced() {
        val data = ExportData(
            listOf(Macro(id = "../evil", name = "A", steps = listOf(Step("x", id = "a/b")))),
            emptyMap(),
        )
        val macro = MacroImport.resolve(emptyList(), data, counter()).macros.single()
        assertEquals("new-1", macro.id)
        assertEquals("new-2", macro.steps.single().id)
    }

    @Test fun iconStepWithoutImageFallsBackToPosition() {
        val step = Step("x", MatchMode.ICON, region = Region(1, 2, 3, 4), hasIcon = true, id = "s1")
        val data = ExportData(listOf(Macro(id = "m1", name = "A", steps = listOf(step))), emptyMap())
        val result = MacroImport.resolve(emptyList(), data, counter()).macros.single().steps.single()
        assertEquals(MatchMode.POSITION, result.mode)
        assertFalse(result.hasIcon)
    }

    @Test fun valuesAreClamped() {
        val step = Step("x", timeoutMs = 1L, maxScrolls = 999, id = "s1")
        val macro = Macro(id = "m1", name = "A", steps = listOf(step), repeatCount = 5000, repeatDelayMs = -5L)
        val result = MacroImport.resolve(emptyList(), ExportData(listOf(macro), emptyMap()), counter()).macros.single()
        assertEquals(999, result.repeatCount)
        assertEquals(0L, result.repeatDelayMs)
        assertEquals(1_000L, result.steps.single().timeoutMs)
        assertEquals(50, result.steps.single().maxScrolls)
    }
}
