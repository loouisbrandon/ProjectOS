package io.github.margantcovka.tvlauncher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import io.github.margantcovka.tvlauncher.R

/** Собирает все плитки главного экрана и применяет порядок и скрытие из [LauncherPrefs]. */
class LauncherRepository(private val context: Context, private val spec: TileSpec) {

    val prefs = LauncherPrefs(context)
    private val apps = AppSource(context, spec)
    private val symbols = SymbolTiles(context, spec)
    private val inputs = InputSource(context, symbols)

    /** Последний набор плиток в порядке по умолчанию: настройки переставляют его без перечитывания системы. */
    @Volatile private var tiles: List<LauncherTile> = emptyList()

    fun load(): Catalog {
        if (tiles.isEmpty()) spec.shadow.prepareToDraw()
        val activities = apps.launcherActivities()
        // ТВ-приложение производителя становится плиткой «Телевизор» в источниках, а не приложением.
        val liveTv = activities.firstOrNull { it.info.activityInfo.packageName in TV_APPS }
            ?.info?.activityInfo?.let { ComponentName(it.packageName, it.name) }
        val appTiles = apps.load(activities, exclude = TV_APPS, previous = tiles)
        tiles = buildList {
            addAll(appTiles)
            addAll(inputs.load(liveTv))
            addAll(projector())
            addAll(more())
        }
        return arrange()
    }

    fun arrange(): Catalog = Catalog.arrange(tiles, prefs)

    private fun projector(): List<LauncherTile> = buildList {
        shortcut("usb", R.string.tile_usb, R.drawable.ic_usb, component("com.droidlogic.FileBrower", ".FileBrower"))
        shortcut("projection", R.string.tile_projection, R.drawable.ic_projection, Intent("action.htcsettings.prjsettings"))
        shortcut("audio", R.string.tile_audio, R.drawable.ic_display_sound, Intent(Settings.ACTION_SOUND_SETTINGS).apply {
            component = ComponentName("com.android.tv.settings", "com.android.tv.settings.device.displaysound.DisplaySoundActivity")
        })
        shortcut("wifi", R.string.tile_wifi, R.drawable.ic_wifi, Intent(Settings.ACTION_WIFI_SETTINGS))
        shortcut("bluetooth", R.string.tile_bluetooth, R.drawable.ic_bluetooth, Intent("action.htcsettings.bluetooth"))
        shortcut("android", R.string.tile_android, R.drawable.ic_settings, Intent(Settings.ACTION_SETTINGS))
    }

    private fun MutableList<LauncherTile>.shortcut(
        key: String,
        label: Int,
        icon: Int,
        intent: Intent,
    ) {
        @Suppress("DEPRECATION")
        val target = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo ?: return
        if (!target.exported || !target.enabled || !target.applicationInfo.enabled || target.permission != null) return
        add(symbols.tile(
            "projector:$key", context.getString(label), Section.PROJECTOR,
            TileAction.Native(intent.setComponent(ComponentName(target.packageName, target.name))), icon,
        ))
    }

    private fun component(pkg: String, name: String): Intent =
        Intent(Intent.ACTION_MAIN).setComponent(ComponentName.createRelative(pkg, name))

    private fun more(): List<LauncherTile> {
        val list = mutableListOf(
            symbols.tile("more:launcher", context.getString(R.string.tile_home_screen), Section.MORE, TileAction.LauncherSettings, R.drawable.ic_apps),
        )
        // Если стандартный экран отключён (чтобы Home открывал этот лаунчер), плитка ведёт
        // на его страницу в настройках с кнопкой «Включить» — так можно вернуться без компьютера.
        for (stock in STOCK_HOMES) {
            val enabled = apps.isEnabled(stock.packageName) ?: continue
            val action = if (enabled) TileAction.Activity(stock) else TileAction.AppDetails(stock.packageName)
            list += symbols.tile("more:stockhome", context.getString(R.string.tile_stock_home), Section.MORE, action, R.drawable.ic_home)
            break
        }
        return list
    }

    private companion object {
        val TV_APPS = setOf("com.mediatek.wwtv.tvcenter", "com.android.tv", "com.google.android.tv")
        val STOCK_HOMES = listOf(
            ComponentName("com.master.t972", "com.master.t972.MainActivity"),
            ComponentName("com.google.android.tvlauncher", "com.google.android.tvlauncher.MainActivity"),
        )
    }
}
