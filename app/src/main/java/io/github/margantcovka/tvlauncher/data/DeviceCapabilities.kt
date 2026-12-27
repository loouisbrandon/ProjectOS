package io.github.margantcovka.tvlauncher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.os.Build
import android.provider.Settings

/** Only public controls and explicitly verified native activities. */
class DeviceCapabilities(private val context: Context) {
    enum class Panel(val intent: () -> Intent) {
        PROJECTION({ Intent("action.htcsettings.prjsettings").setPackage("com.htc.htcsettings") }),
        DISPLAY_SOUND({
            Intent(Settings.ACTION_SOUND_SETTINGS).setComponent(ComponentName(
                "com.android.tv.settings", "com.android.tv.settings.device.displaysound.DisplaySoundActivity",
            ))
        }),
        NETWORK({ Intent(Settings.ACTION_WIFI_SETTINGS) }),
        BLUETOOTH({ Intent("action.htcsettings.bluetooth").setPackage("com.htc.htcsettings") }),
        USB({ Intent(Intent.ACTION_MAIN).setComponent(ComponentName.createRelative("com.droidlogic.FileBrower", ".FileBrower")) }),
        LANGUAGE({ Intent(Settings.ACTION_LOCALE_SETTINGS) }),
        DATE({ Intent(Settings.ACTION_DATE_SETTINGS) }),
        ABOUT({ Intent(Settings.ACTION_DEVICE_INFO_SETTINGS) }),
        STORAGE({ Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS) }),
        DREAM({ Intent(Settings.ACTION_DREAM_SETTINGS) }),
        SYSTEM({ Intent(Settings.ACTION_SETTINGS) }),
    }

    @Suppress("DEPRECATION")
    fun available(): Map<Panel, Intent> = Panel.entries.mapNotNull { panel ->
        val intent = panel.intent()
        val target = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo
            ?: return@mapNotNull null
        if (!target.exported || !target.enabled || !target.applicationInfo.enabled) return@mapNotNull null
        if (target.permission != null && context.checkSelfPermission(target.permission) != PackageManager.PERMISSION_GRANTED) {
            return@mapNotNull null
        }
        panel to intent.setComponent(ComponentName(target.packageName, target.name))
    }.toMap()

    private val audio = context.getSystemService(AudioManager::class.java)
    val adjustableVolume get() = audio != null && !audio.isVolumeFixed
    fun muted(): Boolean? = runCatching { audio?.isStreamMute(AudioManager.STREAM_MUSIC) }.getOrNull()
    fun volume() = audio?.let { "${it.getStreamVolume(AudioManager.STREAM_MUSIC)} / ${it.getStreamMaxVolume(AudioManager.STREAM_MUSIC)}" }.orEmpty()
    fun adjustVolume(direction: Int) {
        if (adjustableVolume) runCatching { audio?.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0) }
    }

    fun networkAddress(): String {
        val network = context.getSystemService(ConnectivityManager::class.java) ?: return ""
        return network.getLinkProperties(network.activeNetwork)?.linkAddresses
            ?.mapNotNull { it.address as? java.net.Inet4Address }?.firstOrNull()?.hostAddress.orEmpty()
    }

    fun device() = "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}"
}
