package io.github.margantcovka.tvlauncher.data

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.ColorUtils

/**
 * Всё, что дорого рисовать на слабом GPU телевизора (скруглённые углы, тени, размытие),
 * готовится здесь один раз на CPU. На экране остаются только готовые картинки.
 */
object Images {

    /** Apenas luz e cor difusas chegam à prateleira superior. */
    const val SHELF_W = 32
    const val SHELF_H = 14

    /** Finaliza o bitmap privado do cartão in-place, sem outra cópia ARGB. */
    fun roundedTile(content: Bitmap, spec: TileSpec): Bitmap {
        val outside = Path().apply {
            addRoundRect(0f, 0f, spec.widthPx.toFloat(), spec.heightPx.toFloat(), spec.cornerPx, spec.cornerPx, Path.Direction.CW)
            fillType = Path.FillType.INVERSE_WINDING
        }
        val clear = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        Canvas(content).drawPath(outside, clear)
        return content
    }

    /** A continuous backdrop keeps the installed app's original icon recognizable. */
    fun iconContent(icon: Bitmap, width: Int, height: Int, fallback: Int): Bitmap {
        val edges = edgeColors(icon, fallback)
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        drawCardBackdrop(canvas, width, height, edges.first, edges.second)
        val left = (width - icon.width) / 2
        val top = (height - icon.height) / 2
        canvas.drawBitmap(icon, null, Rect(left, top, left + icon.width, top + icon.height), null)
        return out
    }

    fun drawCardBackdrop(canvas: Canvas, width: Int, height: Int, light: Int, dark: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, width * 0.82f, height.toFloat(), light, dark, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawPaint(paint)
        paint.shader = android.graphics.LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(0x28FFFFFF, Color.TRANSPARENT, 0x30000000),
            floatArrayOf(0f, 0.48f, 1f), Shader.TileMode.CLAMP,
        )
        canvas.drawPaint(paint)
    }

    /** Общая мягкая тень под плиткой в фокусе (размер плитки + поля под размытие). */
    fun tileShadow(widthPx: Int, heightPx: Int, cornerPx: Float, blurPx: Float): Pair<Bitmap, Int> {
        val margin = (blurPx * 2).toInt()
        val out = Bitmap.createBitmap(widthPx + 2 * margin, heightPx + 2 * margin, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(170, 0, 0, 0)
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
        val dy = blurPx * 0.5f
        Canvas(out).drawRoundRect(
            RectF(margin.toFloat(), margin + dy, (margin + widthPx).toFloat(), margin + heightPx + dy),
            cornerPx, cornerPx, paint,
        )
        return out to margin
    }

    fun tileSpec(widthPx: Int, heightPx: Int, cornerPx: Float, shadowBlurPx: Float) =
        TileSpec(widthPx, heightPx, cornerPx, shadowBlurPx)

    /**
     * Сильно размытая, насыщенная и притемнённая копия для фона top shelf,
     * обрезанная по центру под пропорции области полки.
     */
    fun shelfPixels(source: Bitmap): IntArray {
        val cropH = (source.width * SHELF_H / SHELF_W).coerceIn(1, source.height)
        val top = (source.height - cropH) / 2
        val bmp = Bitmap.createBitmap(SHELF_W, SHELF_H, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawBitmap(
            source, Rect(0, top, source.width, top + cropH), Rect(0, 0, SHELF_W, SHELF_H),
            Paint(Paint.FILTER_BITMAP_FLAG),
        )
        val px = IntArray(SHELF_W * SHELF_H)
        bmp.getPixels(px, 0, SHELF_W, 0, 0, SHELF_W, SHELF_H)
        val scratch = IntArray(px.size)
        repeat(2) {
            boxBlur(px, scratch, SHELF_W, SHELF_H)
            boxBlur(scratch, px, SHELF_H, SHELF_W)
        }
        for (i in px.indices) px[i] = tone(px[i])
        return px
    }

    /** Estende as bordas de ícones opacos. Para ícones recortados, usa a tinta do símbolo. */
    private fun edgeColors(icon: Bitmap, fallback: Int): Pair<Int, Int> {
        val sample = IntArray(maxOf(icon.width, icon.height))
        val top = icon.height / 5
        val length = icon.height - top * 2
        fun edge(x: Int): Int? {
            icon.getPixels(sample, 0, 1, x, top, 1, length)
            return averageInk(sample, length, length / 2)
        }
        val inset = icon.width / 32
        val left = edge(inset)
        val right = edge(icon.width - inset - 1)
        if (left != null && right != null) return left to right

        icon.getPixels(sample, 0, icon.width, 0, icon.height / 2, icon.width, 1)
        val ink = averageInk(sample, icon.width, 1) ?: return fallback to fallback
        // Preserva contraste de símbolos escuros, inclusive na projeção com luz ambiente.
        if (ColorUtils.calculateLuminance(ink) < 0.16) {
            return ColorUtils.blendARGB(ink, Color.WHITE, 0.93f) to ColorUtils.blendARGB(ink, Color.WHITE, 0.72f)
        }
        return ColorUtils.blendARGB(fallback, ink, 0.28f) to ColorUtils.blendARGB(fallback, Color.BLACK, 0.45f)
    }

    private fun averageInk(sample: IntArray, length: Int, minimum: Int): Int? {
        var red = 0
        var green = 0
        var blue = 0
        var count = 0
        for (index in 0 until length) {
            val color = sample[index]
            if (Color.alpha(color) < 200) continue
            red += Color.red(color)
            green += Color.green(color)
            blue += Color.blue(color)
            count++
        }
        if (count < maxOf(1, minimum)) return null
        return Color.rgb(red / count, green / count, blue / count)
    }

    /** Janela de cinco amostras. A transposição deixa a próxima passagem ler linhas contíguas. */
    private fun boxBlur(source: IntArray, output: IntArray, width: Int, height: Int) {
        for (y in 0 until height) {
            val row = y * width
            var red = 0
            var green = 0
            var blue = 0
            for (offset in -2..2) {
                val pixel = source[row + offset.coerceAtLeast(0)]
                red += Color.red(pixel)
                green += Color.green(pixel)
                blue += Color.blue(pixel)
            }
            for (x in 0 until width) {
                output[x * height + y] = Color.rgb(red / 5, green / 5, blue / 5)
                val leaving = source[row + (x - 2).coerceAtLeast(0)]
                val entering = source[row + (x + 3).coerceAtMost(width - 1)]
                red += Color.red(entering) - Color.red(leaving)
                green += Color.green(entering) - Color.green(leaving)
                blue += Color.blue(entering) - Color.blue(leaving)
            }
        }
    }

    /** Чуть насыщеннее и темнее, как у фона top shelf в tvOS. */
    private fun tone(c: Int): Int {
        val r = Color.red(c); val g = Color.green(c); val b = Color.blue(c)
        val gray = 0.299f * r + 0.587f * g + 0.114f * b
        fun ch(v: Int) = ((gray + (v - gray) * 1.4f) * 0.72f).toInt().coerceIn(0, 255)
        return Color.rgb(ch(r), ch(g), ch(b))
    }
}
