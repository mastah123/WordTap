package com.wordtap.app

import com.wordtap.app.engine.GrayImage
import com.wordtap.app.engine.IconMatcher
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IconMatcherTest {
    /** A high-contrast checkerboard standing in for an icon. */
    private fun checker(size: Int = 48, cell: Int = 8) = GrayImage(
        size,
        size,
        IntArray(size * size) { i ->
            val x = i % size
            val y = i / size
            if ((x / cell + y / cell) % 2 == 0) 30 else 220
        },
    )

    private fun plainScreen(width: Int, height: Int, value: Int = 128) =
        GrayImage(width, height, IntArray(width * height) { value })

    private fun screenWith(icon: GrayImage, spots: List<Pair<Int, Int>>, brighten: Int = 0): GrayImage {
        val screen = plainScreen(360, 480)
        for ((x0, y0) in spots) {
            for (y in 0 until icon.height) {
                for (x in 0 until icon.width) {
                    screen.pixels[(y0 + y) * screen.width + x0 + x] =
                        (icon.pixels[y * icon.width + x] + brighten).coerceIn(0, 255)
                }
            }
        }
        return screen
    }

    private fun assertNear(matches: List<IconMatcher.Match>, x: Int, y: Int) =
        assertTrue("no match near $x,$y in $matches", matches.any { abs(it.x - x) <= 2 && abs(it.y - y) <= 2 })

    @Test fun findsTheIconWhereItWasPlaced() {
        val icon = checker()
        assertNear(IconMatcher.find(screenWith(icon, listOf(100 to 200)), icon), 100, 200)
    }

    @Test fun findsTheIconAfterABrightnessChange() {
        val icon = checker()
        assertNear(IconMatcher.find(screenWith(icon, listOf(60 to 120), brighten = 30), icon), 60, 120)
    }

    @Test fun findsBothCopies() {
        val icon = checker()
        val matches = IconMatcher.find(screenWith(icon, listOf(40 to 40, 240 to 300)), icon)
        assertNear(matches, 40, 40)
        assertNear(matches, 240, 300)
    }

    @Test fun plainScreenHasNoMatch() =
        assertTrue(IconMatcher.find(plainScreen(360, 480), checker()).isEmpty())

    @Test fun templateLargerThanScreenIsIgnored() =
        assertTrue(IconMatcher.find(plainScreen(30, 30), checker()).isEmpty())

    @Test fun flatTemplateIsRefused() {
        val flat = plainScreen(40, 40)
        assertFalse(IconMatcher.hasEnoughContrast(flat))
        assertTrue(IconMatcher.find(plainScreen(200, 200), flat).isEmpty())
    }

    @Test fun contrastyTemplateIsAccepted() = assertTrue(IconMatcher.hasEnoughContrast(checker()))

    @Test fun downscaleAveragesBlocks() {
        val img = GrayImage(4, 2, intArrayOf(10, 20, 100, 200, 30, 40, 100, 200))
        val small = img.downscale(2)
        assertEquals(2, small.width)
        assertEquals(1, small.height)
        assertEquals(25, small.pixels[0])
        assertEquals(150, small.pixels[1])
    }
}
