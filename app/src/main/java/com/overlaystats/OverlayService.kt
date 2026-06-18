package com.overlaystats

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Choreographer
import android.view.WindowManager
import androidx.core.app.NotificationCompat

/**
 * Service foreground qui :
 *  - crée et attache l'OverlayView
 *  - collecte les stats via SystemStatsHelper
 *  - met à jour l'overlay à intervalle régulier
 *  - calcule les FPS via Choreographer
 *  - répond aux broadcasts de mise à jour des préférences
 */
class OverlayService : Service() {

    companion object {
        var isRunning = false
        const val ACTION_REFRESH_PREFS = "com.overlaystats.REFRESH_PREFS"
        private const val NOTIF_CHANNEL_ID = "overlay_stats_channel"
        private const val NOTIF_ID = 1
    }

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: OverlayView
    private lateinit var statsHelper: SystemStatsHelper
    private lateinit var prefs: AppPreferences

    private val handler = Handler(Looper.getMainLooper())

    // ─── FPS via Choreographer ─────────────────────────────────────────────────
    private var frameCount = 0
    private var lastFpsTimestamp = System.currentTimeMillis()
    private var currentFps = 0

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            frameCount++
            val now = System.currentTimeMillis()
            val delta = now - lastFpsTimestamp
            if (delta >= 1000L) {
                currentFps = (frameCount * 1000L / delta).toInt()
                frameCount = 0
                lastFpsTimestamp = now
            }
            if (isRunning) Choreographer.getInstance().postFrameCallback(this)
        }
    }

    // ─── Runnable de mise à jour des stats ────────────────────────────────────
    private val updateRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            refreshStats()
            handler.postDelayed(this, prefs.refreshRateMs)
        }
    }

    // ─── Lifecycle ────────────────────────────────────────────────────────────

    override fun onCreate() {
        super.onCreate()
        isRunning = true

        prefs = AppPreferences(this)
        statsHelper = SystemStatsHelper(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        createNotificationChannel()
        startForeground(NOTIF_ID, buildNotification())

        overlayView = OverlayView(this, windowManager, prefs)
        overlayView.attach()

        Choreographer.getInstance().postFrameCallback(frameCallback)
        handler.post(updateRunnable)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_REFRESH_PREFS -> {
                // Appelé depuis SettingsActivity pour appliquer les changements à chaud
                overlayView.applyPreferences()
                // Recalculer l'intervalle de rafraîchissement
                handler.removeCallbacks(updateRunnable)
                handler.postDelayed(updateRunnable, prefs.refreshRateMs)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        handler.removeCallbacks(updateRunnable)
        overlayView.detach()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ─── Mise à jour des métriques ────────────────────────────────────────────

    private fun refreshStats() {
        val cpuTemp  = statsHelper.getCpuTempCelsius()
        val cpuUsage = statsHelper.getCpuUsagePercent()
        val gpuTemp  = statsHelper.getGpuTempCelsius()
        val ramInfo  = statsHelper.getRamInfo()
        val batInfo  = statsHelper.getBatteryInfo()

        overlayView.updateStats(
            fps         = currentFps,
            cpuTempC    = cpuTemp,
            cpuUsage    = cpuUsage,
            gpuTempC    = gpuTemp,
            ramInfo     = ramInfo,
            batteryInfo = batInfo
        )
    }

    // ─── Notification foreground ──────────────────────────────────────────────

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            NOTIF_CHANNEL_ID,
            "Overlay Stats",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Notification de service pour l'overlay de stats"
            setShowBadge(false)
        }
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 0,
            Intent(this, OverlayService::class.java).apply { action = "STOP" },
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, NOTIF_CHANNEL_ID)
            .setContentTitle("Overlay Stats actif")
            .setContentText("Appuyez pour ouvrir les paramètres")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_delete, "Arrêter", stopIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }
}
