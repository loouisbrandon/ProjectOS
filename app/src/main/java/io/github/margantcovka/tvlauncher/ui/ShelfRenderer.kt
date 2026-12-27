package io.github.margantcovka.tvlauncher.ui

import android.graphics.Bitmap
import android.graphics.Color
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.margantcovka.tvlauncher.data.Images

/** Small, opaque backdrops are generated once per focus target and reused. */
class ShelfRenderer(private val background: Int, private val highlight: Int, private val artworkStrength: Float) {
    private val backdrops = LruCache<IntArray, ImageBitmap>(Tokens.columns)

    fun render(pixels: IntArray): ImageBitmap {
        backdrops.get(pixels)?.let { return it }
        val width = Images.SHELF_W
        val shelfRows = Images.SHELF_H
        val height = shelfRows * 2
        val output = IntArray(width * height) { background }
        for (y in 0 until shelfRows) {
            val progress = y.toFloat() / (shelfRows - 1)
            val falloff = minOf(0.65f + progress, 1f - progress)
            val keep = falloff * artworkStrength
            for (x in 0 until width) {
                val index = y * width + x
                val pixel = pixels[index]
                val glow = (x.toFloat() / (width - 1)) * falloff
                output[index] = Color.rgb(
                    blend(blend(Color.red(background), Color.red(highlight), glow), Color.red(pixel), keep),
                    blend(blend(Color.green(background), Color.green(highlight), glow), Color.green(pixel), keep),
                    blend(blend(Color.blue(background), Color.blue(highlight), glow), Color.blue(pixel), keep),
                )
            }
        }
        return Bitmap.createBitmap(output, width, height, Bitmap.Config.ARGB_8888)
            .asImageBitmap().also { backdrops.put(pixels, it) }
    }

    private fun blend(background: Int, foreground: Int, keep: Float): Int =
        (background + (foreground - background) * keep).toInt()
}
