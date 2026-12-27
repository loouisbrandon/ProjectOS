package io.github.margantcovka.tvlauncher.data

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import java.io.File
import java.util.Locale

internal class DeviceDiagnostics(private val context: Context) {
    private var previousCpu: Pair<Long, Long>? = null

    fun sample(): List<Pair<String, String>> {
        val manager = context.getSystemService(ActivityManager::class.java)
        val memory = ActivityManager.MemoryInfo().also { manager?.getMemoryInfo(it) }
        val disk = StatFs(context.filesDir.absolutePath)
        val cpus = Runtime.getRuntime().availableProcessors()
        val frequency = (0 until cpus).mapNotNull { core ->
            read("/sys/devices/system/cpu/cpu$core/cpufreq/scaling_cur_freq")?.trim()?.toLongOrNull()
                ?.takeIf { it > 0 }?.let { "$core: ${it / 1000} MHz" }
        }
        val meminfo = read("/proc/meminfo").orEmpty()
        fun memField(key: String) = meminfo.lineSequence().firstOrNull { it.startsWith("$key:") }
            ?.substringAfter(':')?.trim()?.substringBefore(' ')?.toLongOrNull()
        val swap = memField("SwapTotal")
        val free = memField("SwapFree")
        val zram = read("/sys/block/zram0/mm_stat")?.trim()?.split(Regex("\\s+"))?.getOrNull(2)?.toLongOrNull()
        val thermal = if (Build.VERSION.SDK_INT >= 29) context.getSystemService(PowerManager::class.java)?.currentThermalStatus else null
        val temperatures = (0..15).mapNotNull { zone ->
            val base = "/sys/class/thermal/thermal_zone$zone"
            val type = read("$base/type")?.trim()?.takeIf {
                val normalized = it.lowercase(Locale.ROOT)
                normalized.contains("cpu") || normalized.contains("gpu") || normalized.contains("soc")
            } ?: return@mapNotNull null
            val value = read("$base/temp")?.trim()?.toIntOrNull()?.takeIf { it in -30000..150000 } ?: return@mapNotNull null
            "$type: ${String.format(Locale.getDefault(), "%.1f", value / 1000.0)} °C"
        }
        @Suppress("DEPRECATION")
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        return listOf(
            "ProjectOS" to version,
            "Hardware" to "${Build.MANUFACTURER} · ${Build.MODEL} · ${Build.HARDWARE}",
            "Android / ABI" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.SUPPORTED_ABIS.firstOrNull().orEmpty()}",
            "Tempo de atividade" to android.text.format.DateUtils.formatElapsedTime(SystemClock.elapsedRealtime() / 1000),
            "CPU" to (cpuLoad() ?: "Métrica indisponível"),
            "Frequência dos núcleos" to frequency.joinToString(" · ").ifBlank { "Indisponível" },
            "GPU / OpenGL ES" to ("Modelo indisponível · ES " + (manager?.deviceConfigurationInfo?.glEsVersion ?: "indisponível")),
            "RAM disponível / total" to if (memory.totalMem > 0) "${mib(memory.availMem)} / ${mib(memory.totalMem)}" else "Indisponível",
            "RAM em uso" to if (memory.totalMem > 0) mib(memory.totalMem - memory.availMem) else "Indisponível",
            "Swap em uso / total" to if (swap != null && free != null) "${mib((swap - free) * 1024)} / ${mib(swap * 1024)}" else "Indisponível",
            "ZRAM física" to (zram?.let(::mib) ?: "Indisponível"),
            "Dados livres / total" to "${mib(disk.availableBytes)} / ${mib(disk.totalBytes)}",
            "Sensores de CPU/GPU/SoC" to temperatures.joinToString(" · ").ifBlank { "Temperatura indisponível" },
            "Estado térmico Android" to (listOf("Normal", "Leve", "Moderado", "Severo", "Crítico", "Emergência", "Desligamento")
                .getOrNull(thermal ?: -1) ?: "Indisponível"),
        )
    }

    private fun cpuLoad(): String? {
        val values = read("/proc/stat")?.lineSequence()?.firstOrNull()?.trim()?.split(Regex("\\s+"))
            ?.takeIf { it.firstOrNull() == "cpu" }?.drop(1)?.take(8)?.mapNotNull(String::toLongOrNull) ?: return null
        if (values.size != 8) return null
        val next = values.sum() to values[3] + values[4]
        val old = previousCpu
        previousCpu = next
        if (old == null || next.first <= old.first) return "Medindo…"
        val total = next.first - old.first
        val idle = next.second - old.second
        return "${(100 * (total - idle) / total).coerceIn(0, 100)}%"
    }

    private fun read(path: String) = runCatching { File(path).readText() }.getOrNull()
    private fun mib(bytes: Long) = "${bytes / 1048576} MiB"
}
