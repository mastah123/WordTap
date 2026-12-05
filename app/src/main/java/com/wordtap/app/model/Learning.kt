package com.wordtap.app.model

/** The situation a hint was learned in. Hints are only used again in the same situation. */
data class Profile(
    val pkg: String,
    val width: Int,
    val height: Int,
    val fontScale: Float,
) {
    fun key(): String = "$pkg|${width}x$height|fs$fontScale"
}

/** One verified success of a step: where the target was, how many scrolls it took, how long finding took. */
data class Observation(
    val region: Region,
    val scrolls: Int,
    val findMillis: Long,
    val via: String,
)

data class StepLearning(
    val profile: Profile,
    val stepId: String,
    /** Rolling window of the latest verified successes. */
    val observations: List<Observation>,
    /** Hint failures in a row. */
    val misses: Int,
    val updatedAt: Long,
)

/** Observations collected during one run, saved only if the run finishes. */
data class PendingEntry(
    val profile: Profile,
    val stepId: String,
    val observations: List<Observation>,
)

fun learningKey(profile: Profile, stepId: String): String = "${profile.key()}#$stepId"
