package com.overlaystats

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.overlaystats.databinding.ActivitySettingsBinding

/**
 * Écran de personnalisation complet.
 * Chaque modification est sauvegardée en temps réel et
 * l'overlay est mis à jour immédiatement via un broadcast au service.
 */
class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var prefs: AppPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = AppPreferences(this)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = "Personnalisation"

        loadCurrentSettings()
        setupListeners()
    }

    // ─── Charger les valeurs actuelles dans l'UI ───────────────────────────────

    private fun loadCurrentSettings() {
        // Métriques visibles
        binding.switchFps.isChecked          = prefs.showFps
        binding.switchCpuTemp.isChecked      = prefs.showCpuTemp
        binding.switchCpuUsage.isChecked     = prefs.showCpuUsage
        binding.switchGpuTemp.isChecked      = prefs.showGpuTemp
        binding.switchRam.isChecked          = prefs.showRam
        binding.switchBatteryTemp.isChecked  = prefs.showBatteryTemp
        binding.switchBatteryLevel.isChecked = prefs.showBatteryLevel

        // Apparence
        binding.seekTextSize.progress      = prefs.textSize.toInt()
        binding.tvTextSizeValue.text       = "${prefs.textSize.toInt()} sp"
        binding.seekBgOpacity.progress     = prefs.backgroundOpacity
        binding.tvBgOpacityValue.text      = "${(prefs.backgroundOpacity * 100 / 255)}%"

        // Orientation
        binding.radioVertical.isChecked   = prefs.layoutOrientation == "VERTICAL"
        binding.radioHorizontal.isChecked = prefs.layoutOrientation == "HORIZONTAL"

        // Intervalle de rafraîchissement
        val options = refreshRateOptions()
        val currentIndex = options.indexOfFirst { it.first == prefs.refreshRateMs }
        binding.spinnerRefreshRate.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_item,
            options.map { it.second }
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        if (currentIndex >= 0) binding.spinnerRefreshRate.setSelection(currentIndex)

        // Seuils d'alerte
        binding.seekCpuTempWarn.progress = prefs.cpuTempWarnThreshold
        binding.tvCpuTempWarnValue.text  = "${prefs.cpuTempWarnThreshold}°C"
        binding.seekGpuTempWarn.progress = prefs.gpuTempWarnThreshold
        binding.tvGpuTempWarnValue.text  = "${prefs.gpuTempWarnThreshold}°C"
        binding.seekFpsWarn.progress     = prefs.fpsWarnThreshold
        binding.tvFpsWarnValue.text      = "${prefs.fpsWarnThreshold} FPS"

        // Démarrer au boot
        binding.switchStartOnBoot.isChecked = prefs.startOnBoot

        // Aperçu des couleurs
        refreshColorPreviews()
    }

    private fun refreshColorPreviews() {
        binding.btnColorFps.setBackgroundColor(prefs.colorFps)
        binding.btnColorCpu.setBackgroundColor(prefs.colorCpu)
        binding.btnColorGpu.setBackgroundColor(prefs.colorGpu)
        binding.btnColorRam.setBackgroundColor(prefs.colorRam)
        binding.btnColorBattery.setBackgroundColor(prefs.colorBattery)
        binding.btnColorBg.setBackgroundColor(prefs.backgroundColor)
    }

    // ─── Listeners ────────────────────────────────────────────────────────────

    private fun setupListeners() {

        // Visibilité
        binding.switchFps.setOnCheckedChangeListener          { _, c -> prefs.showFps = c; notifyService() }
        binding.switchCpuTemp.setOnCheckedChangeListener      { _, c -> prefs.showCpuTemp = c; notifyService() }
        binding.switchCpuUsage.setOnCheckedChangeListener     { _, c -> prefs.showCpuUsage = c; notifyService() }
        binding.switchGpuTemp.setOnCheckedChangeListener      { _, c -> prefs.showGpuTemp = c; notifyService() }
        binding.switchRam.setOnCheckedChangeListener          { _, c -> prefs.showRam = c; notifyService() }
        binding.switchBatteryTemp.setOnCheckedChangeListener  { _, c -> prefs.showBatteryTemp = c; notifyService() }
        binding.switchBatteryLevel.setOnCheckedChangeListener { _, c -> prefs.showBatteryLevel = c; notifyService() }

        // Taille du texte
        binding.seekTextSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) {
                val size = progress.coerceAtLeast(8)
                prefs.textSize = size.toFloat()
                binding.tvTextSizeValue.text = "$size sp"
            }
            override fun onStartTrackingTouch(sb: SeekBar) {}
            override fun onStopTrackingTouch(sb: SeekBar) { notifyService() }
        })

        // Opacité fond
        binding.seekBgOpacity.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) {
                prefs.backgroundOpacity = progress
                binding.tvBgOpacityValue.text = "${(progress * 100 / 255)}%"
            }
            override fun onStartTrackingTouch(sb: SeekBar) {}
            override fun onStopTrackingTouch(sb: SeekBar) { notifyService() }
        })

        // Orientation
        binding.radioVertical.setOnCheckedChangeListener { _, checked ->
            if (checked) { prefs.layoutOrientation = "VERTICAL"; notifyService() }
        }
        binding.radioHorizontal.setOnCheckedChangeListener { _, checked ->
            if (checked) { prefs.layoutOrientation = "HORIZONTAL"; notifyService() }
        }

        // Intervalle de rafraîchissement
        binding.spinnerRefreshRate.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: android.view.View?, pos: Int, id: Long) {
                prefs.refreshRateMs = refreshRateOptions()[pos].first
                notifyService()
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        // Seuils d'alerte
        binding.seekCpuTempWarn.setOnSeekBarChangeListener(simpleSeekListener { v ->
            prefs.cpuTempWarnThreshold = v
            binding.tvCpuTempWarnValue.text = "${v}°C"
        })
        binding.seekGpuTempWarn.setOnSeekBarChangeListener(simpleSeekListener { v ->
            prefs.gpuTempWarnThreshold = v
            binding.tvGpuTempWarnValue.text = "${v}°C"
        })
        binding.seekFpsWarn.setOnSeekBarChangeListener(simpleSeekListener { v ->
            prefs.fpsWarnThreshold = v
            binding.tvFpsWarnValue.text = "${v} FPS"
        })

        // Démarrer au boot
        binding.switchStartOnBoot.setOnCheckedChangeListener { _, c -> prefs.startOnBoot = c }

        // Couleurs (palette prédéfinie simplifiée)
        binding.btnColorFps.setOnClickListener     { showColorPicker("fps") }
        binding.btnColorCpu.setOnClickListener     { showColorPicker("cpu") }
        binding.btnColorGpu.setOnClickListener     { showColorPicker("gpu") }
        binding.btnColorRam.setOnClickListener     { showColorPicker("ram") }
        binding.btnColorBattery.setOnClickListener { showColorPicker("battery") }
        binding.btnColorBg.setOnClickListener      { showColorPicker("bg") }

        // Réinitialiser
        binding.btnReset.setOnClickListener { resetToDefaults() }
    }

    // ─── Color picker simplifié ───────────────────────────────────────────────

    private val colorPalette = listOf(
        "#FFFFFF" to "Blanc",    "#000000" to "Noir",
        "#FF0000" to "Rouge",    "#00FF00" to "Vert vif",
        "#0000FF" to "Bleu",     "#FFFF00" to "Jaune",
        "#FF6B6B" to "Rouge doux","#FFD93D" to "Jaune doux",
        "#6BCB77" to "Vert doux","#4D96FF" to "Bleu doux",
        "#00FFFF" to "Cyan",     "#FF00FF" to "Magenta",
        "#FFA500" to "Orange",   "#9B59B6" to "Violet",
        "#CCCCCC" to "Gris clair","#888888" to "Gris"
    )

    private fun showColorPicker(target: String) {
        val colors = colorPalette.map { Color.parseColor(it.first) }
        val names  = colorPalette.map { it.second }

        val gridView = GridView(this).apply {
            numColumns = 4
            adapter = ColorAdapter(this@SettingsActivity, colors)
            setPadding(16, 16, 16, 16)
        }

        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("Choisir une couleur")
            .setView(gridView)
            .setNegativeButton("Annuler", null)
            .create()

        gridView.setOnItemClickListener { _, _, position, _ ->
            val color = colors[position]
            when (target) {
                "fps"     -> prefs.colorFps     = color
                "cpu"     -> prefs.colorCpu     = color
                "gpu"     -> prefs.colorGpu     = color
                "ram"     -> prefs.colorRam     = color
                "battery" -> prefs.colorBattery = color
                "bg"      -> prefs.backgroundColor = color
            }
            refreshColorPreviews()
            notifyService()
            dialog.dismiss()
        }
        dialog.show()
    }

    // ─── Reset ────────────────────────────────────────────────────────────────

    private fun resetToDefaults() {
        prefs.showFps = true; prefs.showCpuTemp = true; prefs.showCpuUsage = true
        prefs.showGpuTemp = true; prefs.showRam = true
        prefs.showBatteryTemp = true; prefs.showBatteryLevel = true
        prefs.textSize = 12f; prefs.backgroundOpacity = 170
        prefs.backgroundColor = Color.BLACK
        prefs.colorFps = Color.parseColor("#00FF00")
        prefs.colorCpu = Color.parseColor("#FF6B6B")
        prefs.colorGpu = Color.parseColor("#FFD93D")
        prefs.colorRam = Color.parseColor("#6BCB77")
        prefs.colorBattery = Color.parseColor("#4D96FF")
        prefs.layoutOrientation = "VERTICAL"
        prefs.refreshRateMs = 1000L
        prefs.cpuTempWarnThreshold = 80; prefs.gpuTempWarnThreshold = 85; prefs.fpsWarnThreshold = 30
        loadCurrentSettings()
        notifyService()
        Toast.makeText(this, "Paramètres réinitialisés", Toast.LENGTH_SHORT).show()
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private fun refreshRateOptions() = listOf(
        500L   to "Très rapide (500ms)",
        1000L  to "Normal (1s)",
        2000L  to "Économique (2s)",
        5000L  to "Lent (5s)"
    )

    /** Notifie le service que les préférences ont changé */
    private fun notifyService() {
        if (OverlayService.isRunning) {
            val intent = Intent(this, OverlayService::class.java).apply {
                action = OverlayService.ACTION_REFRESH_PREFS
            }
            startService(intent)
        }
    }

    private fun simpleSeekListener(onChange: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) { onChange(progress) }
        override fun onStartTrackingTouch(sb: SeekBar) {}
        override fun onStopTrackingTouch(sb: SeekBar) { notifyService() }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
