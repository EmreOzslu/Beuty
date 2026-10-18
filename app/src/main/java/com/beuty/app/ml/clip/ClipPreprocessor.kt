package com.beuty.app.ml.clip

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.IOException
import java.nio.FloatBuffer
import kotlin.math.roundToInt

/** CLIP girdisi: kısa kenar 224'e ölçekle, ortadan kırp, normalize et, NCHW. */
object ClipPreprocessor {
    const val SIZE = 224
    private val MEAN = floatArrayOf(0.48145466f, 0.4578275f, 0.40821073f)
    private val STD = floatArrayOf(0.26862954f, 0.26130258f, 0.27577711f)

    fun load(context: Context, uri: Uri): FloatBuffer {
        val bitmap = decode(context, uri)
        val scale = SIZE.toFloat() / minOf(bitmap.width, bitmap.height)
        val width = maxOf(SIZE, (bitmap.width * scale).roundToInt())
        val height = maxOf(SIZE, (bitmap.height * scale).roundToInt())
        val scaled = Bitmap.createScaledBitmap(bitmap, width, height, true)
        val cropped = Bitmap.createBitmap(scaled, (width - SIZE) / 2, (height - SIZE) / 2, SIZE, SIZE)

        val pixels = IntArray(SIZE * SIZE)
        cropped.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
        val plane = SIZE * SIZE
        val buffer = FloatBuffer.allocate(3 * plane)
        for (i in pixels.indices) {
            val c = pixels[i]
            buffer.put(i, ((c shr 16 and 0xFF) / 255f - MEAN[0]) / STD[0])
            buffer.put(plane + i, ((c shr 8 and 0xFF) / 255f - MEAN[1]) / STD[1])
            buffer.put(2 * plane + i, ((c and 0xFF) / 255f - MEAN[2]) / STD[2])
        }
        return buffer
    }

    /** Büyük görselleri belleğe tam boyutta almadan, 2'nin katlarıyla küçülterek çözer. */
    private fun decode(context: Context, uri: Uri): Bitmap {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= SIZE) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return resolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Görsel çözülemedi: $uri")
    }
}
