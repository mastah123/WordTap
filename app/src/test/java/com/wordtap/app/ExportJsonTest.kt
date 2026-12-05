package com.wordtap.app

import com.wordtap.app.data.ExportJson
import com.wordtap.app.model.Macro
import com.wordtap.app.model.MatchMode
import com.wordtap.app.model.Region
import com.wordtap.app.model.Step
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExportJsonTest {
    @Test fun roundTripKeepsMacrosAndIcons() {
        val macros = listOf(
            Macro(
                id = "m1",
                name = "Auto report",
                steps = listOf(
                    Step("Report", id = "s1"),
                    Step("Icon at 5,6", MatchMode.ICON, region = Region(1, 2, 3, 4), hasIcon = true, id = "s2"),
                ),
            ),
        )
        val icons = mapOf("s2" to byteArrayOf(1, 2, 3, 4, 5))
        val decoded = ExportJson.decode(ExportJson.encode(macros, icons))!!
        assertEquals(macros, decoded.macros)
        assertArrayEquals(byteArrayOf(1, 2, 3, 4, 5), decoded.icons["s2"])
    }

    @Test fun otherJsonIsRejected() =
        assertNull(ExportJson.decode("""{"version":1,"macros":[]}"""))

    @Test fun garbageIsRejected() = assertNull(ExportJson.decode("not json at all"))
}
