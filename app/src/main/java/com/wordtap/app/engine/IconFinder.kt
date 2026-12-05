package com.wordtap.app.engine

import android.graphics.Bitmap
import android.graphics.Rect
import com.wordtap.app.data.IconStore
import com.wordtap.app.model.Region
import com.wordtap.app.model.Step
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Finds a step's saved icon image on the screen. Searches near the usual spot first, then everywhere. */
class IconFinder(private val screenshotter: Screenshotter, private val icons: IconStore) {

    suspend fun findAll(step: Step, hint: Region?): List<Rect> {
        val template = icons.load(step.id) ?: return emptyList()
        val screenshot = screenshotter.capture() ?: return emptyList()
        return withContext(Dispatchers.Default) {
            val t = template.toGray()
            val s = screenshot.toGray()
            var matches = emptyList<IconMatcher.Match>()
            if (hint != null) {
                val padX = maxOf(t.width, MIN_PAD)
                val padY = maxOf(t.height, MIN_PAD)
                val left = (hint.left - padX).coerceAtLeast(0)
                val top = (hint.top - padY).coerceAtLeast(0)
                val right = (hint.right + padX).coerceAtMost(s.width)
                val bottom = (hint.bottom + padY).coerceAtMost(s.height)
                if (right - left >= t.width && bottom - top >= t.height) {
                    matches = IconMatcher.find(s.crop(left, top, right - left, bottom - top), t)
                        .map { it.copy(x = it.x + left, y = it.y + top) }
                }
            }
            if (matches.isEmpty()) matches = IconMatcher.find(s, t)
            matches.map { Rect(it.x, it.y, it.x + t.width, it.y + t.height) }
        }
    }

    private companion object {
        const val MIN_PAD = 120
    }
}

/** Converts a software bitmap to grayscale. */
internal fun Bitmap.toGray(): GrayImage {
    val w = width
    val h = height
    val argb = IntArray(w * h)
    getPixels(argb, 0, w, 0, 0, w, h)
    val gray = IntArray(w * h)
    for (i in argb.indices) {
        val c = argb[i]
        gray[i] = (((c shr 16) and 0xFF) * 299 + ((c shr 8) and 0xFF) * 587 + (c and 0xFF) * 114) / 1000
    }
    return GrayImage(w, h, gray)
}
