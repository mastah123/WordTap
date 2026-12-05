package com.wordtap.app.engine

/** A grayscale picture (0..255 per pixel), free of Android types so the matcher can be unit tested. */
class GrayImage(val width: Int, val height: Int, val pixels: IntArray) {
    init {
        require(pixels.size == width * height) { "pixel count does not match size" }
    }

    /** Shrinks the picture by averaging factor x factor blocks. */
    fun downscale(factor: Int): GrayImage {
        if (factor <= 1) return this
        val w = width / factor
        val h = height / factor
        val out = IntArray(w * h)
        val area = factor * factor
        for (y in 0 until h) {
            for (x in 0 until w) {
                var sum = 0
                for (dy in 0 until factor) {
                    val row = (y * factor + dy) * width + x * factor
                    for (dx in 0 until factor) sum += pixels[row + dx]
                }
                out[y * w + x] = sum / area
            }
        }
        return GrayImage(w, h, out)
    }

    fun crop(left: Int, top: Int, w: Int, h: Int): GrayImage {
        val out = IntArray(w * h)
        for (y in 0 until h) System.arraycopy(pixels, (top + y) * width + left, out, y * w, w)
        return GrayImage(w, h, out)
    }
}
