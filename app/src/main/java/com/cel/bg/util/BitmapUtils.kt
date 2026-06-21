package com.cel.bg.util

import android.graphics.Bitmap
import kotlin.math.max
import kotlin.math.min

object BitmapUtils {

    const val MAX_DISPLAY_PX = 2048

    fun scaleToFit(bitmap: Bitmap, maxWidth: Int, maxHeight: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxWidth && h <= maxHeight) return bitmap
        val scale = min(maxWidth.toFloat() / w, maxHeight.toFloat() / h)
        val nw = max(1, (w * scale).toInt())
        val nh = max(1, (h * scale).toInt())
        return Bitmap.createScaledBitmap(bitmap, nw, nh, true)
    }

    fun forDisplay(bitmap: Bitmap, maxPx: Int = MAX_DISPLAY_PX): Bitmap =
        scaleToFit(bitmap, maxPx, maxPx)

    /** Same pixel size + aspect for before/after compare slider. */
    fun createComparePair(
        imageBytes: ByteArray?,
        resultBitmap: Bitmap,
        sourceWidth: Int,
        sourceHeight: Int,
    ): Pair<Bitmap, Bitmap> {
        val scale = min(
            MAX_DISPLAY_PX.toFloat() / sourceWidth,
            MAX_DISPLAY_PX.toFloat() / sourceHeight,
            1f,
        )
        val w = max(1, (sourceWidth * scale).toInt())
        val h = max(1, (sourceHeight * scale).toInt())

        val after = if (resultBitmap.width == w && resultBitmap.height == h) {
            resultBitmap
        } else {
            Bitmap.createScaledBitmap(resultBitmap, w, h, true)
        }

        if (imageBytes == null) return after to after

        var decoded = ImageOrientation.decodeOrientedBitmap(imageBytes, max(w, h))
        if (decoded.width != w || decoded.height != h) {
            val scaled = Bitmap.createScaledBitmap(decoded, w, h, true)
            if (scaled !== decoded) decoded.recycle()
            decoded = scaled
        }
        return decoded to after
    }

    private fun min(a: Float, b: Float, c: Float): Float = min(min(a, b), c)
}
