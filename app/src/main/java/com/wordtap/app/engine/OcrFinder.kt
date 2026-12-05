package com.wordtap.app.engine

import android.graphics.Bitmap
import android.graphics.Rect
import com.wordtap.app.model.Step

/** Finds or reads text from a screenshot, for screens that expose no accessibility text. */
class OcrFinder(private val screenshotter: Screenshotter, private val ocr: OcrEngine) {

    /** Bounding boxes (screen pixels) of text lines matching the step. */
    suspend fun findAll(step: Step): List<Rect> {
        val bitmap = screenshotter.capture() ?: return emptyList()
        val text = ocr.read(bitmap) ?: return emptyList()
        val found = mutableListOf<Rect>()
        for (block in text.textBlocks) {
            for (line in block.lines) {
                val box = line.boundingBox ?: continue
                if (TextMatcher.matches(line.text, step.word, step.mode)) found.add(box)
            }
        }
        return found
    }

    /** All text inside (and just around) the box, joined into one line. Null if nothing was read. */
    suspend fun readRegion(box: Rect): String? {
        val bitmap = screenshotter.capture() ?: return null
        val left = (box.left - PAD).coerceIn(0, bitmap.width - 1)
        val top = (box.top - PAD).coerceIn(0, bitmap.height - 1)
        val right = (box.right + PAD).coerceIn(left + 1, bitmap.width)
        val bottom = (box.bottom + PAD).coerceIn(top + 1, bitmap.height)
        var crop = Bitmap.createBitmap(bitmap, left, top, right - left, bottom - top)
        val shortSide = minOf(crop.width, crop.height)
        if (shortSide < MIN_SIDE) {
            val scale = MIN_SIDE.toFloat() / shortSide
            crop = Bitmap.createScaledBitmap(crop, (crop.width * scale).toInt(), (crop.height * scale).toInt(), true)
        }
        val text = ocr.read(crop) ?: return null
        val joined = text.textBlocks.flatMap { it.lines }.joinToString(" ") { it.text }.trim()
        return joined.take(MAX_LABEL).ifBlank { null }
    }

    private companion object {
        const val PAD = 8
        const val MIN_SIDE = 64
        const val MAX_LABEL = 60
    }
}
