package com.wordtap.app.engine

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.text.Text
import com.wordtap.app.model.Region
import com.wordtap.app.model.Step

/** What was found inside a drawn box: its text (if any) and a picture of it. */
data class RegionRead(val text: String?, val icon: Bitmap?)

/** Finds or reads text from a screenshot, for screens that expose no accessibility text. */
class OcrFinder(private val screenshotter: Screenshotter, private val ocr: OcrEngine) {

    /**
     * Bounding boxes (screen pixels) of text lines matching the step.
     * With a [hint] the area around it is read first (faster), then the whole screen from the same screenshot.
     */
    suspend fun findAll(step: Step, hint: Region? = null): List<Rect> {
        val bitmap = screenshotter.capture() ?: return emptyList()
        if (hint != null) {
            val area = hintArea(hint, bitmap.width, bitmap.height)
            if (area != null) {
                val crop = Bitmap.createBitmap(bitmap, area.left, area.top, area.width(), area.height())
                val found = matchLines(ocr.read(crop), step, area.left, area.top)
                if (found.isNotEmpty()) return found
            }
        }
        return matchLines(ocr.read(bitmap), step, 0, 0)
    }

    /** Reads the text in (and just around) the box from one screenshot, and keeps a picture of the box itself. */
    suspend fun readRegion(box: Rect): RegionRead {
        val bitmap = screenshotter.capture() ?: return RegionRead(null, null)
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
        val text = ocr.read(crop)?.let { read ->
            read.textBlocks.flatMap { it.lines }.joinToString(" ") { it.text }.trim().take(MAX_LABEL).ifBlank { null }
        }

        val iconLeft = box.left.coerceIn(0, bitmap.width - 1)
        val iconTop = box.top.coerceIn(0, bitmap.height - 1)
        val iconRight = box.right.coerceIn(iconLeft + 1, bitmap.width)
        val iconBottom = box.bottom.coerceIn(iconTop + 1, bitmap.height)
        val icon = Bitmap.createBitmap(bitmap, iconLeft, iconTop, iconRight - iconLeft, iconBottom - iconTop)
        return RegionRead(text, icon)
    }

    private fun hintArea(hint: Region, width: Int, height: Int): Rect? {
        val padX = maxOf((hint.right - hint.left) / 2, MIN_HINT_PAD)
        val padY = maxOf((hint.bottom - hint.top) / 2, MIN_HINT_PAD)
        val left = (hint.left - padX).coerceAtLeast(0)
        val top = (hint.top - padY).coerceAtLeast(0)
        val right = (hint.right + padX).coerceAtMost(width)
        val bottom = (hint.bottom + padY).coerceAtMost(height)
        return if (right - left >= MIN_SIDE && bottom - top >= MIN_SIDE) Rect(left, top, right, bottom) else null
    }

    private fun matchLines(text: Text?, step: Step, dx: Int, dy: Int): List<Rect> {
        if (text == null) return emptyList()
        val found = mutableListOf<Rect>()
        for (block in text.textBlocks) {
            for (line in block.lines) {
                val box = line.boundingBox ?: continue
                if (TextMatcher.matches(line.text, step.word, step.mode)) {
                    found.add(Rect(box).apply { offset(dx, dy) })
                }
            }
        }
        return found
    }

    private companion object {
        const val PAD = 8
        const val MIN_SIDE = 64
        const val MIN_HINT_PAD = 150
        const val MAX_LABEL = 60
    }
}
