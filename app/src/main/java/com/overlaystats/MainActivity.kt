package com.overlaystats

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.overlaystats.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val prefs by lazy { AppPreferences(this) }

    // Launcher pour la permission overlay
    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Settings.canDrawOverlays(this)) {
            startOverlayService()
        } else {
            Toast.makeText(this, "Permission overlay refusée", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        updateServiceStatus()
    }

    override fun onResume() {
        super.onResume()
        updateServiceStatus()
    }

    private fun setupUI() {
        // Bouton démarrer / arrêter overlay
        binding.btnToggleOverlay.setOnClickListener {
            if (OverlayService.isRunning) {
                stopOverlayService()
            } else {
                requestOverlayPermissionAndStart()
            }
        }

        // Bouton paramètres
        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        // Info permission
        binding.btnPermissionInfo.setOnClickListener {
            openOverlayPermissionSettings()
        }
    }

    private fun updateServiceStatus() {
        val running = OverlayService.isRunning
        binding.btnToggleOverlay.text = if (running) "⏹ Arrêter l'overlay" else "▶ Démarrer l'overlay"
        binding.tvStatus.text = if (running) "✅ Overlay actif" else "⭕ Overlay inactif"
        binding.tvPermissionStatus.text = if (Settings.canDrawOverlays(this))
            "✅ Permission overlay accordée" else "❌ Permission overlay manquante"
    }

    private fun requestOverlayPermissionAndStart() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Accordez la permission d'affichage par-dessus les autres apps", Toast.LENGTH_LONG).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            overlayPermissionLauncher.launch(intent)
        } else {
            startOverlayService()
        }
    }

    private fun startOverlayService() {
        val intent = Intent(this, OverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        updateServiceStatus()
    }

    private fun stopOverlayService() {
        stopService(Intent(this, OverlayService::class.java))
        updateServiceStatus()
    }

    private fun openOverlayPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }
}
