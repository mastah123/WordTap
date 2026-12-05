package com.wordtap.app.engine

import android.graphics.Bitmap
import android.graphics.Rect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class Source { ACCESSIBILITY, OCR, NONE }

/** [icon] is a picture of the box, kept when no text was found so it can be matched as an image. */
data class Detection(val label: String, val source: Source, val icon: Bitmap? = null)

/** Works out what is inside a drawn box: accessibility text first, then OCR, else just a picture. */
class RegionAnalyzer(private val engine: Engine) {

    suspend fun analyze(box: Rect): Detection {
        val fromTree = withContext(Dispatchers.Default) { engine.nodes.textInRegion(box) }
        if (!fromTree.isNullOrBlank()) return Detection(fromTree, Source.ACCESSIBILITY)
        val read = engine.ocrFinder.readRegion(box)
        val text = read.text
        if (!text.isNullOrBlank()) return Detection(text, Source.OCR)
        return Detection("", Source.NONE, read.icon)
    }
}
