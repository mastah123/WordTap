package com.wordtap.app.engine

import android.graphics.Rect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class Source { ACCESSIBILITY, OCR, NONE }

data class Detection(val label: String, val source: Source)

/** Works out what is inside a drawn box: accessibility text first, then OCR, else nothing. */
class RegionAnalyzer(private val engine: Engine) {

    suspend fun analyze(box: Rect): Detection {
        val fromTree = withContext(Dispatchers.Default) { engine.nodes.textInRegion(box) }
        if (!fromTree.isNullOrBlank()) return Detection(fromTree, Source.ACCESSIBILITY)
        val fromOcr = engine.ocrFinder.readRegion(box)
        if (!fromOcr.isNullOrBlank()) return Detection(fromOcr, Source.OCR)
        return Detection("", Source.NONE)
    }
}
