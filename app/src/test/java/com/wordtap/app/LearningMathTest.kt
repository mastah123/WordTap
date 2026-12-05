package com.wordtap.app

import com.wordtap.app.engine.LearningMath
import com.wordtap.app.model.Observation
import com.wordtap.app.model.PendingEntry
import com.wordtap.app.model.Profile
import com.wordtap.app.model.Region
import com.wordtap.app.model.StepLearning
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningMathTest {
    private val profile = Profile("com.example.app", 1000, 2400, 1.0f)

    private fun obs(
        scrolls: Int = 0,
        millis: Long = 800L,
        left: Int = 100,
        top: Int = 2000,
        right: Int = 300,
        bottom: Int = 2100,
    ) = Observation(Region(left, top, right, bottom), scrolls, millis, "accessibility")

    private fun learning(observations: List<Observation>, misses: Int = 0) =
        StepLearning(profile, "step-1", observations, misses, 0L)

    @Test fun noHintsBeforeThreeObservations() {
        val two = listOf(obs(), obs())
        assertNull(LearningMath.regionHint(two))
        assertEquals(0, LearningMath.scrollHint(two))
        assertEquals(5_000L, LearningMath.adaptiveTimeoutMs(5_000L, two))
    }

    @Test fun regionHintIsTheMedian() {
        val hint = LearningMath.regionHint(listOf(obs(left = 100), obs(left = 110), obs(left = 900)))
        assertEquals(110, hint!!.left)
    }

    @Test fun scrolledObservationsGiveNoRegionHint() =
        assertNull(LearningMath.regionHint(listOf(obs(scrolls = 3), obs(scrolls = 3), obs(scrolls = 3))))

    @Test fun scrollHintStopsOnePageEarly() =
        assertEquals(3, LearningMath.scrollHint(listOf(obs(scrolls = 4), obs(scrolls = 5), obs(scrolls = 4))))

    @Test fun scrollHintIgnoredWhenMostRunsNeedNoScroll() =
        assertEquals(0, LearningMath.scrollHint(listOf(obs(), obs(), obs(), obs(scrolls = 4))))

    @Test fun smallScrollCountsGiveNoFastScroll() =
        assertEquals(0, LearningMath.scrollHint(listOf(obs(scrolls = 2), obs(scrolls = 2), obs(scrolls = 2))))

    @Test fun slowLoadingExtendsTimeout() {
        val slow = listOf(obs(millis = 6_000), obs(millis = 7_000), obs(millis = 7_000))
        assertEquals(11_000L, LearningMath.adaptiveTimeoutMs(5_000L, slow))
    }

    @Test fun timeoutNeverExceedsTripleTheSetting() {
        val verySlow = listOf(obs(millis = 40_000), obs(millis = 40_000), obs(millis = 40_000))
        assertEquals(15_000L, LearningMath.adaptiveTimeoutMs(5_000L, verySlow))
    }

    @Test fun fastLoadingKeepsTheSetTimeout() {
        val fast = listOf(obs(millis = 500), obs(millis = 400), obs(millis = 600))
        assertEquals(5_000L, LearningMath.adaptiveTimeoutMs(5_000L, fast))
    }

    @Test fun nearAndFar() {
        val hint = Region(100, 2000, 300, 2100)
        assertTrue(LearningMath.isNear(Region(150, 2010, 350, 2110), hint))
        assertFalse(LearningMath.isNear(Region(800, 400, 1000, 500), hint))
    }

    @Test fun twoMissesInARowDropTheHint() {
        var l = learning(listOf(obs(), obs(), obs()))
        l = LearningMath.applyResult(l, hit = false, now = 1L)
        assertEquals(1, l.misses)
        assertEquals(3, l.observations.size)
        l = LearningMath.applyResult(l, hit = false, now = 2L)
        assertTrue(l.observations.isEmpty())
        assertEquals(0, l.misses)
    }

    @Test fun aHitClearsTheMissCount() {
        val l = LearningMath.applyResult(learning(listOf(obs(), obs(), obs()), misses = 1), hit = true, now = 1L)
        assertEquals(0, l.misses)
        assertEquals(3, l.observations.size)
    }

    @Test fun mergeKeepsOnlyTheLatestTwenty() {
        val existing = learning(List(15) { obs(millis = it.toLong()) })
        val pending = PendingEntry(profile, "step-1", List(10) { obs(millis = 100L + it) })
        val merged = LearningMath.merge(existing, pending, 5L)
        assertEquals(LearningMath.MAX_OBSERVATIONS, merged.observations.size)
        assertEquals(109L, merged.observations.last().findMillis)
    }

    @Test fun positionLabels() {
        assertEquals("at the bottom", LearningMath.positionLabel(Region(400, 1900, 600, 2100), 1000, 2400))
        assertEquals("in the center", LearningMath.positionLabel(Region(400, 1100, 600, 1300), 1000, 2400))
        assertEquals("at the top left", LearningMath.positionLabel(Region(0, 0, 100, 100), 1000, 2400))
    }

    @Test fun describeMentionsPlaceAndSpeed() {
        val text = LearningMath.describe(learning(List(4) { obs() }))
        assertTrue(text.contains("bottom left"))
        assertTrue(text.contains("0.8s"))
        assertTrue(text.contains("4 runs"))
    }

    @Test fun describeShowsProgressBeforeEnoughData() =
        assertEquals("Learning: 2 of 3 runs", LearningMath.describe(learning(listOf(obs(), obs()))))
}
