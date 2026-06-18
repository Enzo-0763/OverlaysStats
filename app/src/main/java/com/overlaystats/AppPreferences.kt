package com.overlaystats

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color

/**
 * Centralise toutes les préférences utilisateur de l'overlay.
 * Chaque propriété est persistée dans SharedPreferences.
 */
class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("overlay_prefs", Context.MODE_PRIVATE)

    // ─── Visibilité des métriques ─────────────────────────────────────────────

    var showFps: Boolean
        get() = prefs.getBoolean("show_fps", true)
        set(v) = prefs.edit().putBoolean("show_fps", v).apply()

    var showCpuTemp: Boolean
        get() = prefs.getBoolean("show_cpu_temp", true)
        set(v) = prefs.edit().putBoolean("show_cpu_temp", v).apply()

    var showCpuUsage: Boolean
        get() = prefs.getBoolean("show_cpu_usage", true)
        set(v) = prefs.edit().putBoolean("show_cpu_usage", v).apply()

    var showGpuTemp: Boolean
        get() = prefs.getBoolean("show_gpu_temp", true)
        set(v) = prefs.edit().putBoolean("show_gpu_temp", v).apply()

    var showRam: Boolean
        get() = prefs.getBoolean("show_ram", true)
        set(v) = prefs.edit().putBoolean("show_ram", v).apply()

    var showBatteryTemp: Boolean
        get() = prefs.getBoolean("show_battery_temp", true)
        set(v) = prefs.edit().putBoolean("show_battery_temp", v).apply()

    var showBatteryLevel: Boolean
        get() = prefs.getBoolean("show_battery_level", true)
        set(v) = prefs.edit().putBoolean("show_battery_level", v).apply()

    // ─── Apparence ────────────────────────────────────────────────────────────

    var textSize: Float
        get() = prefs.getFloat("text_size", 12f)
        set(v) = prefs.edit().putFloat("text_size", v).apply()

    var backgroundOpacity: Int          // 0–255
        get() = prefs.getInt("bg_opacity", 170)
        set(v) = prefs.edit().putInt("bg_opacity", v).apply()

    var backgroundColor: Int           // couleur RGB (sans alpha, appliquée avec opacity)
        get() = prefs.getInt("bg_color", Color.BLACK)
        set(v) = prefs.edit().putInt("bg_color", v).apply()

    var textColor: Int
        get() = prefs.getInt("text_color", Color.WHITE)
        set(v) = prefs.edit().putInt("text_color", v).apply()

    // Couleurs par métrique
    var colorFps: Int
        get() = prefs.getInt("color_fps", Color.parseColor("#00FF00"))
        set(v) = prefs.edit().putInt("color_fps", v).apply()

    var colorCpu: Int
        get() = prefs.getInt("color_cpu", Color.parseColor("#FF6B6B"))
        set(v) = prefs.edit().putInt("color_cpu", v).apply()

    var colorGpu: Int
        get() = prefs.getInt("color_gpu", Color.parseColor("#FFD93D"))
        set(v) = prefs.edit().putInt("color_gpu", v).apply()

    var colorRam: Int
        get() = prefs.getInt("color_ram", Color.parseColor("#6BCB77"))
        set(v) = prefs.edit().putInt("color_ram", v).apply()

    var colorBattery: Int
        get() = prefs.getInt("color_battery", Color.parseColor("#4D96FF"))
        set(v) = prefs.edit().putInt("color_battery", v).apply()

    // ─── Mise en page ─────────────────────────────────────────────────────────

    /** VERTICAL ou HORIZONTAL */
    var layoutOrientation: String
        get() = prefs.getString("layout_orientation", "VERTICAL") ?: "VERTICAL"
        set(v) = prefs.edit().putString("layout_orientation", v).apply()

    /** Largeur minimale du widget en dp */
    var minWidthDp: Int
        get() = prefs.getInt("min_width_dp", 130)
        set(v) = prefs.edit().putInt("min_width_dp", v).apply()

    // ─── Position ─────────────────────────────────────────────────────────────

    var overlayX: Int
        get() = prefs.getInt("overlay_x", 0)
        set(v) = prefs.edit().putInt("overlay_x", v).apply()

    var overlayY: Int
        get() = prefs.getInt("overlay_y", 100)
        set(v) = prefs.edit().putInt("overlay_y", v).apply()

    // ─── Comportement ─────────────────────────────────────────────────────────

    /** Intervalle de rafraîchissement en millisecondes */
    var refreshRateMs: Long
        get() = prefs.getLong("refresh_rate_ms", 1000L)
        set(v) = prefs.edit().putLong("refresh_rate_ms", v).apply()

    /** Démarrer l'overlay automatiquement au boot */
    var startOnBoot: Boolean
        get() = prefs.getBoolean("start_on_boot", false)
        set(v) = prefs.edit().putBoolean("start_on_boot", v).apply()

    /** Seuil °C au-delà duquel la temp CPU s'affiche en rouge vif */
    var cpuTempWarnThreshold: Int
        get() = prefs.getInt("cpu_temp_warn", 80)
        set(v) = prefs.edit().putInt("cpu_temp_warn", v).apply()

    /** Seuil °C au-delà duquel la temp GPU s'affiche en rouge vif */
    var gpuTempWarnThreshold: Int
        get() = prefs.getInt("gpu_temp_warn", 85)
        set(v) = prefs.edit().putInt("gpu_temp_warn", v).apply()

    /** Seuil FPS en-dessous duquel les FPS s'affichent en rouge */
    var fpsWarnThreshold: Int
        get() = prefs.getInt("fps_warn", 30)
        set(v) = prefs.edit().putInt("fps_warn", v).apply()
}
