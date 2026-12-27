package io.github.margantcovka.tvlauncher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

/** TV-приложения из PackageManager с их баннерами. */
class AppSource(private val context: Context, private val spec: TileSpec) {
    data class Entry(val info: ResolveInfo, val category: String)

    private val pm: PackageManager = context.packageManager

    /** Готовые плитки по ключу: при возврате на экран не перерисовываем то, что не менялось. */
    private val cache = HashMap<String, LauncherTile>()

    /** Activity лаунчера для каждого TV-приложения, кроме нас и [exclude]. */
    fun launcherActivities(): List<Entry> =
        listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
            .flatMap { category ->
                queryActivities(Intent(Intent.ACTION_MAIN).addCategory(category)).map { Entry(it, category) }
            }
            .filter {
                val activity = it.info.activityInfo
                activity.exported && activity.enabled && activity.applicationInfo.enabled &&
                    activity.packageName != context.packageName &&
                    activity.packageName != "io.github.margantcovka.tvlauncher"
            }
            .distinctBy { it.info.activityInfo.packageName }

    fun load(activities: List<Entry>, exclude: Set<String>): List<LauncherTile> {
        val tiles = activities
            .filter { it.info.activityInfo.packageName !in exclude }
            .mapNotNull { entry ->
                runCatching { cachedOrBuild(entry) }
                    .onFailure { Log.w(TAG, "skip ${entry.info.activityInfo.packageName}", it) }
                    .getOrNull()
            }
            .sortedBy { it.title.lowercase() }
        cache.keys.retainAll(tiles.map { it.key }.toSet())
        return tiles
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

    private fun cachedOrBuild(entry: Entry): LauncherTile {
        val info = entry.info
        val activity = info.activityInfo
        val component = ComponentName(activity.packageName, activity.name)
        val key = "app:" + component.flattenToShortString()
        val updatedAt = runCatching {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(activity.packageName, 0).lastUpdateTime
        }.getOrDefault(0L)
        cache[key]?.let { if (it.version == updatedAt && (it.action as TileAction.App).category == entry.category) return it }
        return build(info, component, key, updatedAt, entry.category).also { cache[key] = it }
    }

    private fun build(info: ResolveInfo, component: ComponentName, key: String, updatedAt: Long, category: String): LauncherTile {
        val activity = info.activityInfo
        val title = info.loadLabel(pm).toString().trim().ifEmpty { activity.packageName }
        val banner = activity.loadBanner(pm) ?: activity.applicationInfo.loadBanner(pm)
        val content: Bitmap = if (banner != null) {
            banner.toBitmap(spec.widthPx, spec.heightPx, Bitmap.Config.ARGB_8888)
        } else {
            val icon = info.loadIcon(pm).toBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
            Images.iconContent(icon, spec.widthPx, spec.heightPx, FALLBACK_TILE)
        }
        val image = Images.roundedTile(content, spec).apply { prepareToDraw() }
        return LauncherTile(key, title, Section.APPS, TileAction.App(component, category), image.asImageBitmap(), Images.shelfPixels(content), updatedAt)
    }

    private companion object {
        const val TAG = "AppSource"
        const val ICON_SIZE = 192
        const val FALLBACK_TILE = 0xFF2C2C2E.toInt()
    }
}
