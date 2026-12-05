package com.wordtap.app.engine

import kotlin.math.abs

/**
 * Finds a small picture inside a bigger one. Works coarse to fine: a shrunken search finds candidates,
 * then full-size matching confirms and pins the exact spot. A global brightness change is ignored.
 * Scores are the average difference per pixel (lower is better).
 */
object IconMatcher {
    data class Match(val x: Int, val y: Int, val score: Float)

    private const val MIN_TEMPLATE = 16
    private const val MIN_CONTRAST = 12f
    private const val COARSE_SIDE = 20
    private const val MAX_FACTOR = 4
    private const val COARSE_STRIDE = 2
    private const val COARSE_MAX = 45f
    private const val COARSE_REL = 0.8f
    private const val FINE_MAX = 22f
    private const val FINE_REL = 0.45f
    private const val MAX_CANDIDATES = 12

    /** A flat or faint picture would "match" any empty area, so it is refused. */
    fun hasEnoughContrast(template: GrayImage): Boolean =
        template.width >= MIN_TEMPLATE && template.height >= MIN_TEMPLATE &&
            meanAbsDeviation(template) >= MIN_CONTRAST

    fun find(screen: GrayImage, template: GrayImage, maxMatches: Int = 5): List<Match> {
        if (!hasEnoughContrast(template)) return emptyList()
        if (template.width > screen.width || template.height > screen.height) return emptyList()
        val factor = (minOf(template.width, template.height) / COARSE_SIDE).coerceIn(1, MAX_FACTOR)
        val candidates = coarseCandidates(screen.downscale(factor), template.downscale(factor))
        if (candidates.isEmpty()) return emptyList()

        val templateMean = mean(template)
        val fineLimit = minOf(FINE_MAX, FINE_REL * meanAbsDeviation(template))
        val integral = integral(screen)
        val radius = factor * COARSE_STRIDE + factor
        val results = mutableListOf<Match>()
        for (candidate in candidates) {
            val best = refine(
                screen, integral, template, templateMean,
                candidate.x * factor, candidate.y * factor, radius, fineLimit,
            ) ?: continue
            if (results.none { overlaps(it, best, template) }) results.add(best)
            if (results.size >= maxMatches) break
        }
        return results.sortedBy { it.score }
    }

    private fun coarseCandidates(screen: GrayImage, t: GrayImage): List<Match> {
        if (t.width > screen.width || t.height > screen.height) return emptyList()
        val n = t.width * t.height
        val tMean = mean(t)
        val limit = (minOf(COARSE_MAX, COARSE_REL * meanAbsDeviation(t)) * n).toInt()
        val integral = integral(screen)
        val found = mutableListOf<Match>()
        var y = 0
        while (y <= screen.height - t.height) {
            var x = 0
            while (x <= screen.width - t.width) {
                val offset = windowSum(integral, screen.width, x, y, t.width, t.height) / n - tMean
                val sad = sad(screen, t, x, y, offset, limit)
                if (sad <= limit) found.add(Match(x, y, sad.toFloat() / n))
                x += COARSE_STRIDE
            }
            y += COARSE_STRIDE
        }
        return suppress(found.sortedBy { it.score }, t.width / 2, t.height / 2)
    }

    /** Best full-size position near (cx, cy), or null if nothing is close enough. */
    private fun refine(
        s: GrayImage,
        integral: IntArray,
        t: GrayImage,
        tMean: Int,
        cx: Int,
        cy: Int,
        radius: Int,
        fineLimit: Float,
    ): Match? {
        val n = t.width * t.height
        var bestSad = (fineLimit * n).toInt() + 1
        var best: Match? = null
        val yMin = (cy - radius).coerceAtLeast(0)
        val yMax = (cy + radius).coerceAtMost(s.height - t.height)
        val xMin = (cx - radius).coerceAtLeast(0)
        val xMax = (cx + radius).coerceAtMost(s.width - t.width)
        for (y in yMin..yMax) {
            for (x in xMin..xMax) {
                val offset = windowSum(integral, s.width, x, y, t.width, t.height) / n - tMean
                val sad = sad(s, t, x, y, offset, bestSad - 1)
                if (sad < bestSad) {
                    bestSad = sad
                    best = Match(x, y, sad.toFloat() / n)
                }
            }
        }
        return best
    }

    /** Sum of differences with the brightness offset removed. Stops early once it passes [limit]. */
    private fun sad(s: GrayImage, t: GrayImage, x: Int, y: Int, offset: Int, limit: Int): Int {
        var sum = 0
        for (ty in 0 until t.height) {
            val sRow = (y + ty) * s.width + x
            val tRow = ty * t.width
            for (tx in 0 until t.width) sum += abs(s.pixels[sRow + tx] - t.pixels[tRow + tx] - offset)
            if (sum > limit) return sum
        }
        return sum
    }

    private fun suppress(sorted: List<Match>, halfW: Int, halfH: Int): List<Match> {
        val kept = mutableListOf<Match>()
        for (m in sorted) {
            if (kept.size >= MAX_CANDIDATES) break
            if (kept.none { abs(it.x - m.x) < halfW && abs(it.y - m.y) < halfH }) kept.add(m)
        }
        return kept
    }

    private fun overlaps(a: Match, b: Match, t: GrayImage): Boolean =
        abs(a.x - b.x) < t.width / 2 && abs(a.y - b.y) < t.height / 2

    private fun mean(img: GrayImage): Int = img.pixels.sum() / img.pixels.size

    private fun meanAbsDeviation(img: GrayImage): Float {
        val m = mean(img)
        var sum = 0L
        for (p in img.pixels) sum += abs(p - m)
        return sum.toFloat() / img.pixels.size
    }

    private fun integral(img: GrayImage): IntArray {
        val w = img.width
        val h = img.height
        val out = IntArray((w + 1) * (h + 1))
        for (y in 1..h) {
            var rowSum = 0
            for (x in 1..w) {
                rowSum += img.pixels[(y - 1) * w + (x - 1)]
                out[y * (w + 1) + x] = out[(y - 1) * (w + 1) + x] + rowSum
            }
        }
        return out
    }

    private fun windowSum(integral: IntArray, width: Int, x: Int, y: Int, w: Int, h: Int): Int {
        val stride = width + 1
        return integral[(y + h) * stride + x + w] - integral[y * stride + x + w] -
            integral[(y + h) * stride + x] + integral[y * stride + x]
    }
}
