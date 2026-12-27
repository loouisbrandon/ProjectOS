package io.github.margantcovka.tvlauncher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Log
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** TV-приложения из PackageManager с их баннерами. */
class AppSource(private val context: Context, private val spec: TileSpec) {
    data class Entry(val info: ResolveInfo, val category: String)

    private val pm: PackageManager = context.packageManager

    /** Prefere as atividades de TV e evita listar as outras variantes do próprio launcher. */
    fun launcherActivities(): List<Entry> =
        listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
            .flatMap { category ->
                queryActivities(Intent(Intent.ACTION_MAIN).addCategory(category)).map { Entry(it, category) }
            }
            .filter {
                val activity = it.info.activityInfo
                activity.exported && activity.enabled && activity.applicationInfo.enabled &&
                    activity.packageName != context.packageName &&
                    activity.packageName !in LAUNCHERS
            }
            .distinctBy { it.info.activityInfo.packageName }

    fun load(activities: List<Entry>, exclude: Set<String>, previous: List<LauncherTile> = emptyList()): List<LauncherTile> {
        // Só o catálogo ativo mantém as imagens. Remover um pacote solta sua referência.
        val cache = previous.associateBy { it.key }
        val entries = activities.filter { it.info.activityInfo.packageName !in exclude }
        val size = tileSize(entries.size)
        return entries
            .mapNotNull { entry ->
                runCatching { cachedOrBuild(entry, cache, size) }
                    .onFailure { Log.w(TAG, "skip ${entry.info.activityInfo.packageName}", it) }
                    .getOrNull()
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    }

    /** Acima do orçamento, reduz em blocos de 16 px para evitar redecodificar a cada instalação. */
    private fun tileSize(count: Int): TileSpec {
        val pixels = APP_IMAGE_BYTES / Int.SIZE_BYTES / count.coerceAtLeast(1) - Images.SHELF_W * Images.SHELF_H
        if (spec.widthPx * spec.heightPx <= pixels) return spec
        val units = sqrt(pixels.coerceAtLeast(0) / (16.0 * 9.0)).toInt().coerceAtLeast(2)
        val width = units * 16
        return spec.copy(widthPx = width, heightPx = units * 9, cornerPx = spec.cornerPx * width / spec.widthPx)
    }

    /** null — пакета нет; иначе включён ли он (отключённый через `pm disable-user` остаётся установленным). */
    fun isEnabled(pkg: String): Boolean? = runCatching { pm.getApplicationInfo(pkg, 0).enabled }.getOrNull()

    private fun queryActivities(intent: Intent): List<ResolveInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

    private fun cachedOrBuild(entry: Entry, cache: Map<String, LauncherTile>, size: TileSpec): LauncherTile {
        val info = entry.info
        val activity = info.activityInfo
        val component = ComponentName(activity.packageName, activity.name)
        val key = "app:" + component.flattenToShortString()
        val updatedAt = runCatching {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(activity.packageName, 0).lastUpdateTime
        }.getOrDefault(0L)
        cache[key]?.let {
            if (it.version == updatedAt && it.image.width == size.widthPx && it.image.height == size.heightPx &&
                (it.action as TileAction.App).category == entry.category) return it
        }
        val title = info.loadLabel(pm).toString().trim().ifEmpty { activity.packageName }
        val content = try {
            val banner = activity.loadBanner(pm) ?: activity.applicationInfo.loadBanner(pm)
            banner?.let { bannerContent(it, size) }
        } catch (error: RuntimeException) {
            Log.w(TAG, "Banner indisponível para ${activity.packageName}", error)
            null
        } ?: run {
            val side = (size.heightPx * ICON_SCALE).roundToInt().coerceAtLeast(1)
            val icon = info.loadIcon(pm).toBitmap(side, side, Bitmap.Config.ARGB_8888)
            Images.iconContent(icon, size.widthPx, size.heightPx, FALLBACK_TILE)
        }
        val image = Images.roundedTile(content, size)
        val shelf = Images.shelfPixels(image)
        image.prepareToDraw()
        return LauncherTile(key, title, Section.APPS, TileAction.App(component, entry.category), image.asImageBitmap(), shelf, updatedAt)
    }

    private fun bannerContent(banner: Drawable, size: TileSpec): Bitmap {
        val width = size.widthPx
        val height = size.heightPx
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val ratio = if (banner.intrinsicWidth > 0 && banner.intrinsicHeight > 0) {
            banner.intrinsicWidth.toFloat() / banner.intrinsicHeight
        } else {
            width.toFloat() / height
        }
        val insetX = ((width - height * ratio) / 2f).roundToInt().coerceAtLeast(0)
        val insetY = ((height - width / ratio) / 2f).roundToInt().coerceAtLeast(0)
        out.eraseColor(FALLBACK_TILE)
        banner.setBounds(insetX, insetY, width - insetX, height - insetY)
        val canvas = Canvas(out)
        banner.draw(canvas)
        // Estenda uma borda uniforme preservando todo o conteúdo do banner.
        if (insetY > 0 && insetY < height / 2) {
            for (top in listOf(true, false)) {
                val y = if (top) insetY else height - insetY - 1
                val ink = out.getPixel(0, y)
                if ((1 until width).all { out.getPixel(it, y) == ink }) {
                    val start = if (top) 0 else height - insetY
                    canvas.save()
                    canvas.clipRect(0, start, width, start + insetY)
                    canvas.drawColor(ink)
                    canvas.restore()
                }
            }
        }
        return out
    }

    private companion object {
        const val TAG = "AppSource"
        const val APP_IMAGE_BYTES = 8 * 1024 * 1024
        const val ICON_SCALE = 0.76f
        const val FALLBACK_TILE = 0xFF243044.toInt()
        val LAUNCHERS = setOf(
            "io.github.margantcovka.tvlauncher",
            "io.github.margantcovka.tvlauncher.projectos",
            "io.github.margantcovka.tvlauncher.projectos.cinema",
        )
    }
}
