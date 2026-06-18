package com.overlaystats

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Vue overlay déplaçable affichant les stats système.
 * Gère elle-même son ajout/suppression du WindowManager
 * et son glisser-déposer pour repositionnement.
 */
@SuppressLint("ClickableViewAccessibility")
class OverlayView(
    context: Context,
    private val windowManager: WindowManager,
    private val prefs: AppPreferences
) {

    // ─── Vues ─────────────────────────────────────────────────────────────────

    private val container: LinearLayout = LinearLayout(context)

    private val tvFps     = makeTextView(context)
    private val tvCpu     = makeTextView(context)
    private val tvGpu     = makeTextView(context)
    private val tvRam     = makeTextView(context)
    private val tvBattery = makeTextView(context)

    // ─── WindowManager params ─────────────────────────────────────────────────

    val layoutParams: WindowManager.LayoutParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = prefs.overlayX
        y = prefs.overlayY
    }

    // ─── Init ─────────────────────────────────────────────────────────────────

    init {
        setupContainer()
        setupDrag()
        applyPreferences()
    }

    private fun setupContainer() {
        val orientation = if (prefs.layoutOrientation == "HORIZONTAL")
            LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        container.orientation = orientation
        container.setPadding(dp(8), dp(6), dp(8), dp(6))

        val views = listOf(tvFps, tvCpu, tvGpu, tvRam, tvBattery)
        views.forEach { tv ->
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            if (orientation == LinearLayout.HORIZONTAL) lp.marginEnd = dp(8)
            container.addView(tv, lp)
        }
    }

    // ─── Drag & drop ──────────────────────────────────────────────────────────

    private var dragStartX = 0f
    private var dragStartY = 0f
    private var initialWindowX = 0
    private var initialWindowY = 0
    private var isDragging = false

    private fun setupDrag() {
        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    dragStartX = event.rawX
                    dragStartY = event.rawY
                    initialWindowX = layoutParams.x
                    initialWindowY = layoutParams.y
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - dragStartX).toInt()
                    val dy = (event.rawY - dragStartY).toInt()
                    if (!isDragging && (Math.abs(dx) > 5 || Math.abs(dy) > 5)) {
                        isDragging = true
                    }
                    if (isDragging) {
                        layoutParams.x = initialWindowX + dx
                        layoutParams.y = initialWindowY + dy
                        windowManager.updateViewLayout(container, layoutParams)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    // Sauvegarder la position
                    prefs.overlayX = layoutParams.x
                    prefs.overlayY = layoutParams.y
                    true
                }
                else -> false
            }
        }
    }

    // ─── Apparence ────────────────────────────────────────────────────────────

    fun applyPreferences() {
        // Fond arrondi avec opacité réglable
        val bg = GradientDrawable()
        bg.cornerRadius = dp(8).toFloat()
        val baseColor = prefs.backgroundColor
        val alpha = prefs.backgroundOpacity
        bg.setColor(Color.argb(alpha,
            Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor)))
        container.background = bg

        // Taille de texte
        val sp = prefs.textSize
        tvFps.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        tvCpu.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        tvGpu.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        tvRam.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        tvBattery.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)

        // Couleurs
        tvFps.setTextColor(prefs.colorFps)
        tvCpu.setTextColor(prefs.colorCpu)
        tvGpu.setTextColor(prefs.colorGpu)
        tvRam.setTextColor(prefs.colorRam)
        tvBattery.setTextColor(prefs.colorBattery)

        // Visibilité
        tvFps.visibility     = if (prefs.showFps) View.VISIBLE else View.GONE
        tvCpu.visibility     = if (prefs.showCpuTemp || prefs.showCpuUsage) View.VISIBLE else View.GONE
        tvGpu.visibility     = if (prefs.showGpuTemp) View.VISIBLE else View.GONE
        tvRam.visibility     = if (prefs.showRam) View.VISIBLE else View.GONE
        tvBattery.visibility = if (prefs.showBatteryTemp || prefs.showBatteryLevel) View.VISIBLE else View.GONE

        // Orientation
        container.orientation = if (prefs.layoutOrientation == "HORIZONTAL")
            LinearLayout.HORIZONTAL else LinearLayout.VERTICAL

        windowManager.updateViewLayout(container, layoutParams)
    }

    // ─── Mise à jour des données ───────────────────────────────────────────────

    fun updateStats(
        fps: Int,
        cpuTempC: Float,
        cpuUsage: Float,
        gpuTempC: Float,
        ramInfo: SystemStatsHelper.RamInfo,
        batteryInfo: SystemStatsHelper.BatteryInfo
    ) {
        // FPS
        if (prefs.showFps) {
            tvFps.text = "FPS  $fps"
            tvFps.setTextColor(
                if (fps < prefs.fpsWarnThreshold) Color.RED else prefs.colorFps
            )
        }

        // CPU
        if (prefs.showCpuTemp || prefs.showCpuUsage) {
            val sb = StringBuilder("CPU  ")
            if (prefs.showCpuTemp) {
                val tempStr = if (cpuTempC < 0) "N/A" else "%.0f°C".format(cpuTempC)
                sb.append(tempStr)
                // Alerte chaleur
                if (cpuTempC >= prefs.cpuTempWarnThreshold) {
                    tvCpu.setTextColor(Color.RED)
                } else {
                    tvCpu.setTextColor(prefs.colorCpu)
                }
            }
            if (prefs.showCpuUsage) {
                if (prefs.showCpuTemp) sb.append("  ")
                sb.append("%.0f%%".format(cpuUsage))
            }
            tvCpu.text = sb.toString()
        }

        // GPU
        if (prefs.showGpuTemp) {
            val tempStr = if (gpuTempC < 0) "N/A" else "%.0f°C".format(gpuTempC)
            tvGpu.text = "GPU  $tempStr"
            if (gpuTempC >= prefs.gpuTempWarnThreshold) {
                tvGpu.setTextColor(Color.RED)
            } else {
                tvGpu.setTextColor(prefs.colorGpu)
            }
        }

        // RAM
        if (prefs.showRam) {
            tvRam.text = "RAM  ${ramInfo.availableMb}/${ramInfo.totalMb} Mo"
        }

        // Batterie
        if (prefs.showBatteryTemp || prefs.showBatteryLevel) {
            val sb = StringBuilder("BAT  ")
            if (prefs.showBatteryLevel) {
                val icon = if (batteryInfo.isCharging) "⚡" else ""
                sb.append("${batteryInfo.level}%$icon")
            }
            if (prefs.showBatteryTemp) {
                if (prefs.showBatteryLevel) sb.append("  ")
                sb.append("%.0f°C".format(batteryInfo.tempCelsius))
            }
            tvBattery.text = sb.toString()
        }
    }

    // ─── Cycle de vie ─────────────────────────────────────────────────────────

    fun attach() {
        windowManager.addView(container, layoutParams)
    }

    fun detach() {
        try { windowManager.removeView(container) } catch (_: Exception) {}
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private fun makeTextView(context: Context) = TextView(context).apply {
        setShadowLayer(2f, 1f, 1f, Color.BLACK)
    }

    private fun dp(value: Int): Int =
        (value * container.resources.displayMetrics.density).toInt()
}
