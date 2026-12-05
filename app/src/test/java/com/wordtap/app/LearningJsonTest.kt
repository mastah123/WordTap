package com.wordtap.app

import com.wordtap.app.data.LearningJson
import com.wordtap.app.model.Observation
import com.wordtap.app.model.Profile
import com.wordtap.app.model.Region
import com.wordtap.app.model.StepLearning
import com.wordtap.app.model.learningKey
import org.junit.Assert.assertEquals
import org.junit.Test

class LearningJsonTest {
    @Test fun roundTripKeepsEverything() {
        val profile = Profile("com.example.app", 1080, 2400, 1.15f)
        val learning = StepLearning(
            profile = profile,
            stepId = "step-1",
            observations = listOf(
                Observation(Region(10, 20, 300, 400), 0, 750L, "accessibility"),
                Observation(Region(15, 25, 305, 405), 3, 2_400L, "OCR"),
            ),
            misses = 1,
            updatedAt = 1_700_000_000_000L,
        )
        val map = mapOf(learningKey(profile, "step-1") to learning)
        assertEquals(map, LearningJson.decode(LearningJson.encode(map)))
    }

    @Test fun emptyRoundTrips() =
        assertEquals(emptyMap<String, StepLearning>(), LearningJson.decode(LearningJson.encode(emptyMap())))

    @Test fun differentProfilesStaySeparate() {
        val a = Profile("com.a", 1080, 2400, 1.0f)
        val b = Profile("com.a", 1080, 2400, 1.3f)
        val map = mapOf(
            learningKey(a, "s") to StepLearning(a, "s", emptyList(), 0, 1L),
            learningKey(b, "s") to StepLearning(b, "s", emptyList(), 0, 2L),
        )
        assertEquals(2, LearningJson.decode(LearningJson.encode(map)).size)
    }
}
