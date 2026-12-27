package io.github.margantcovka.tvlauncher.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.util.AtomicFile
import java.io.File
import java.io.IOException

class Wallpaper(private val context: Context) {
    private val file = AtomicFile(File(context.filesDir, "wallpaper.jpg"))

    fun load(): Bitmap? = try {
        file.openRead().use { BitmapFactory.decodeStream(it) }
    } catch (_: IOException) {
        null
    }

    fun saveFrom(uri: Uri): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Invalid image")
        val options = BitmapFactory.Options().apply { inSampleSize = 1 }
        while (maxOf(bounds.outWidth, bounds.outHeight) / options.inSampleSize > 1280) {
            options.inSampleSize *= 2
        }
        val image = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Cannot decode image")
        val scale = maxOf(640f / image.width, 360f / image.height)
        val cropWidth = (640 / scale).toInt().coerceIn(1, image.width)
        val cropHeight = (360 / scale).toInt().coerceIn(1, image.height)
        val left = (image.width - cropWidth) / 2
        val top = (image.height - cropHeight) / 2
        val preview = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888)
        Canvas(preview).drawBitmap(
            image, Rect(left, top, left + cropWidth, top + cropHeight),
            Rect(0, 0, preview.width, preview.height), Paint(Paint.FILTER_BITMAP_FLAG),
        )
        val output = file.startWrite()
        try {
            if (!preview.compress(Bitmap.CompressFormat.JPEG, 85, output)) throw IOException("Cannot save image")
            file.finishWrite(output)
        } catch (error: Exception) {
            file.failWrite(output)
            throw error
        }
        return preview
    }
}
