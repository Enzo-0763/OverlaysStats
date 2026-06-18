package com.overlaystats

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import java.io.File
import java.io.RandomAccessFile

/**
 * Collecte toutes les métriques système :
 * CPU (temp + usage), GPU (temp), RAM, Batterie (temp + niveau).
 *
 * Note : les chemins /sys/ varient selon le SoC (Snapdragon, Exynos, MediaTek, Tensor…).
 * La méthode tryReadSysTemp() parcourt plusieurs chemins connus automatiquement.
 */
class SystemStatsHelper(private val context: Context) {

    // ─── RAM ──────────────────────────────────────────────────────────────────

    data class RamInfo(val availableMb: Long, val totalMb: Long, val usedMb: Long)

    fun getRamInfo(): RamInfo {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val available = info.availMem / (1024 * 1024)
        val total = info.totalMem / (1024 * 1024)
        return RamInfo(available, total, total - available)
    }

    // ─── Batterie ─────────────────────────────────────────────────────────────

    data class BatteryInfo(val level: Int, val tempCelsius: Float, val isCharging: Boolean)

    fun getBatteryInfo(): BatteryInfo {
        val intent = context.registerReceiver(
            null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val temp = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (scale > 0) (level * 100 / scale) else level
        return BatteryInfo(pct, temp, isCharging)
    }

    // ─── CPU ──────────────────────────────────────────────────────────────────

    // Chemins de température CPU connus selon les SoC
    private val cpuTempPaths = listOf(
        "/sys/class/thermal/thermal_zone0/temp",
        "/sys/class/thermal/thermal_zone1/temp",
        "/sys/class/thermal/thermal_zone2/temp",
        "/sys/devices/system/cpu/cpu0/cpufreq/cpu_temp",
        "/sys/class/hwmon/hwmon0/temp1_input",
        "/sys/class/hwmon/hwmon1/temp1_input",
        "/sys/kernel/debug/tegra_soctherm/cpu",           // Tegra
        "/proc/mtktscpu/mtktscpu",                         // MediaTek
        "/sys/devices/platform/tegra-i2c.3/i2c-3/3-004c/temperature"
    )

    // Chemins de température GPU connus
    private val gpuTempPaths = listOf(
        "/sys/class/thermal/thermal_zone3/temp",
        "/sys/class/thermal/thermal_zone4/temp",
        "/sys/class/thermal/thermal_zone5/temp",
        "/sys/devices/platform/kgsl-3d0.0/kgsl/kgsl-3d0/temp",   // Adreno
        "/sys/devices/platform/pvrsrvkm/temp",                      // PowerVR
        "/sys/class/hwmon/hwmon2/temp1_input",
        "/sys/kernel/gpu/gpu_temp"                                   // Samsung Exynos
    )

    fun getCpuTempCelsius(): Float = tryReadSysTemp(cpuTempPaths)

    fun getGpuTempCelsius(): Float = tryReadSysTemp(gpuTempPaths)

    private fun tryReadSysTemp(paths: List<String>): Float {
        for (path in paths) {
            try {
                val raw = File(path).readText().trim()
                // Extraire le premier nombre flottant
                val value = raw.split(Regex("\\s+"))
                    .firstOrNull { it.isNotEmpty() }
                    ?.replace(",", ".")
                    ?.toFloatOrNull() ?: continue
                // Les valeurs > 1000 sont en millièmes de degré
                return if (value > 1000f) value / 1000f else value
            } catch (_: Exception) {}
        }
        return -1f   // -1 = non disponible
    }

    // Calcul de l'utilisation CPU (deux lectures /proc/stat à 250ms d'intervalle)
    private var lastCpuTotal = 0L
    private var lastCpuIdle = 0L

    fun getCpuUsagePercent(): Float {
        return try {
            val line = RandomAccessFile("/proc/stat", "r").use { it.readLine() }
            val parts = line.split(Regex("\\s+")).filter { it.isNotEmpty() }
            // parts[0] = "cpu", [1]=user [2]=nice [3]=system [4]=idle [5]=iowait [6]=irq [7]=softirq
            if (parts.size < 5) return 0f
            val idle = parts[4].toLong()
            val total = parts.drop(1).sumOf { it.toLongOrNull() ?: 0L }
            val diffIdle = idle - lastCpuIdle
            val diffTotal = total - lastCpuTotal
            lastCpuIdle = idle
            lastCpuTotal = total
            if (diffTotal == 0L) return 0f
            ((1f - diffIdle.toFloat() / diffTotal.toFloat()) * 100f).coerceIn(0f, 100f)
        } catch (_: Exception) { 0f }
    }

    // Fréquence CPU en MHz
    fun getCpuFreqMhz(): Int {
        return try {
            val raw = File("/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq")
                .readText().trim().toLong()
            (raw / 1000).toInt()
        } catch (_: Exception) { 0 }
    }
}
