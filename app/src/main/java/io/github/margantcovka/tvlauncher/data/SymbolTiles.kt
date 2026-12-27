package io.github.margantcovka.tvlauncher.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.text.TextPaint
import android.text.TextUtils
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.res.ResourcesCompat
import io.github.margantcovka.tvlauncher.R

/** Pre-rendered gradient cards for projector inputs and launcher shortcuts. */
class SymbolTiles(private val context: Context, private val spec: TileSpec) {

    private val typeface by lazy { ResourcesCompat.getFont(context, R.font.inter_display_semibold) }
    private val cache = LruCache<String, LauncherTile>(24)

    fun tile(key: String, title: String, section: Section, action: TileAction, @DrawableRes icon: Int, dimmed: Boolean = false): LauncherTile {
        val version = (icon.toLong() shl 1) + if (dimmed) 1 else 0
        cache.get(key)?.let { cached ->
            if (cached.version == version && cached.title == title) {
                val sameIntent = cached.action is TileAction.Native && action is TileAction.Native &&
                    cached.action.intent.filterEquals(action.intent)
                if (cached.action == action || sameIntent) return cached
                // O firmware pode trocar a activity de destino sem mudar a arte.
                return cached.copy(action = action).also { cache.put(key, it) }
            }
        }
        val image = Images.roundedTile(draw(title, icon, dimmed), spec)
        val shelf = Images.shelfPixels(image)
        image.prepareToDraw()
        return LauncherTile(key, title, section, action, image.asImageBitmap(), shelf, version, labelInImage = true)
            .also { cache.put(key, it) }
    }

    private fun draw(title: String, @DrawableRes icon: Int, dimmed: Boolean): Bitmap {
        val w = spec.widthPx
        val h = spec.heightPx
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val (top, bottom) = when (icon) {
            R.drawable.ic_hdmi, R.drawable.ic_input, R.drawable.ic_tv -> 0xFF3272D6 to 0xFF162C64
            R.drawable.ic_usb -> 0xFF148A82 to 0xFF153E48
            R.drawable.ic_projection -> 0xFF8454C4 to 0xFF402260
            R.drawable.ic_wifi -> 0xFF2D92B8 to 0xFF184572
            R.drawable.ic_bluetooth -> 0xFF4166C7 to 0xFF252658
            R.drawable.ic_display_sound -> 0xFFB85672 to 0xFF692F51
            R.drawable.ic_apps, R.drawable.ic_home -> 0xFF506681 to 0xFF283446
            else -> 0xFF5E6374 to 0xFF303646
        }
        Images.drawCardBackdrop(canvas, w, h,
            if (dimmed) muted(top.toInt()) else top.toInt(),
            if (dimmed) muted(bottom.toInt()) else bottom.toInt(),
        )

        val ink = if (dimmed) 0xB3FFFFFF.toInt() else Color.WHITE
        val iconSize = (h * 0.44f).toInt().coerceAtLeast(1)
        val drawable = ResourcesCompat.getDrawable(context.resources, icon, null)!!.mutate().apply { setTint(ink) }
        val iconLeft = (w - iconSize) / 2
        val iconTop = (h * 0.15f).toInt()
        drawable.setBounds(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize)
        drawable.draw(canvas)

        val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = h * 0.145f
            textAlign = Paint.Align.CENTER
            typeface = this@SymbolTiles.typeface
            setShadowLayer(h * 0.025f, 0f, h * 0.012f, 0xA0000000.toInt())
        }
        val label = TextUtils.ellipsize(title, text, w * 0.88f, TextUtils.TruncateAt.END)
        canvas.drawText(label.toString(), w / 2f, h * 0.82f, text)
        return out
    }

    private fun muted(color: Int): Int = Color.rgb(
        (Color.red(color) * 0.56f + 14).toInt(),
        (Color.green(color) * 0.56f + 14).toInt(),
        (Color.blue(color) * 0.56f + 14).toInt(),
    )
}
