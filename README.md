# 📊 Overlay Stats — Guide d'installation

Application Android d'overlay affichant en temps réel :
**FPS · Température CPU · Utilisation CPU · Température GPU · RAM · Batterie**

---

## 🚀 Installation rapide

### Prérequis
- Android Studio Hedgehog (2023.1.1) ou plus récent
- SDK Android 26+ (Android 8.0)
- Appareil ou émulateur Android

### Étapes

1. **Ouvrir le projet**
   ```
   File → Open → sélectionner le dossier OverlayStats
   ```

2. **Synchroniser Gradle**
   ```
   File → Sync Project with Gradle Files
   ```

3. **Lancer sur l'appareil**
   ```
   Run → Run 'app'  (Shift+F10)
   ```

4. **Accorder les permissions**
   - Au premier lancement, appuyez sur "Gérer la permission overlay"
   - Activez "Autoriser l'affichage par-dessus d'autres applications"
   - Revenez à l'app et appuyez "Démarrer l'overlay"

---

## 📁 Structure du projet

```
app/src/main/
├── java/com/overlaystats/
│   ├── MainActivity.kt        ← Écran principal (démarrer/arrêter)
│   ├── SettingsActivity.kt    ← Personnalisation complète
│   ├── OverlayService.kt      ← Service foreground (cœur de l'app)
│   ├── OverlayView.kt         ← Widget overlay déplaçable
│   ├── SystemStatsHelper.kt   ← Collecte CPU/GPU/RAM/Batterie
│   ├── AppPreferences.kt      ← Toutes les préférences persistées
│   ├── ColorAdapter.kt        ← Grille de choix de couleur
│   └── BootReceiver.kt        ← Démarrage automatique au boot
└── res/
    ├── layout/
    │   ├── activity_main.xml
    │   └── activity_settings.xml
    └── values/
        ├── colors.xml
        ├── strings.xml
        └── themes.xml
```

---

## ⚙ Personnalisations disponibles

| Paramètre | Options |
|---|---|
| Métriques | FPS, CPU temp, CPU %, GPU temp, RAM, Batterie |
| Taille texte | 8–30 sp (slider) |
| Opacité fond | 0–100% (slider) |
| Couleur fond | 16 couleurs prédéfinies |
| Couleur par métrique | 16 couleurs par ligne |
| Disposition | Vertical ou Horizontal |
| Rafraîchissement | 500ms / 1s / 2s / 5s |
| Seuil CPU rouge | 50–120°C |
| Seuil GPU rouge | 50–120°C |
| Seuil FPS rouge | 5–120 FPS |
| Démarrage auto | Au boot du téléphone |

---

## ⚠ Limitations connues

### Températures CPU/GPU
Les chemins `/sys/class/thermal/` varient selon le fabricant et le SoC.
L'app teste automatiquement plusieurs chemins. Si la valeur affiche **N/A** :
- Snapdragon → vérifier `thermal_zone0` à `thermal_zone5`
- Exynos → vérifier `thermal_zone7` (CPU) et `thermal_zone8` (GPU)
- MediaTek → peut nécessiter `/proc/mtktscpu/`
- Tensor (Pixel) → vérifier `thermal_zone10`+

Modifier `cpuTempPaths` et `gpuTempPaths` dans `SystemStatsHelper.kt`.

### FPS
`Choreographer` mesure les frames du **thread UI d'Android**, pas d'un jeu tiers.
Pour les FPS in-game, il faudrait root + lecture de `/proc/` du processus du jeu.

### Permissions sensibles
`SYSTEM_ALERT_WINDOW` est requise et doit être accordée manuellement.
Sur Android 12+, vérifier que `TYPE_APPLICATION_OVERLAY` n'est pas bloqué
par le constructeur (certains MIUI, ColorOS, etc. ajoutent des restrictions).

---

## 🔧 Adapter à votre SoC

Dans `SystemStatsHelper.kt`, ajouter vos chemins dans les listes :

```kotlin
private val cpuTempPaths = listOf(
    "/sys/class/thermal/thermal_zone0/temp",
    // Ajouter votre chemin ici
    "/votre/chemin/custom/temp"
)
```

Pour trouver vos chemins :
```bash
adb shell ls /sys/class/thermal/
adb shell cat /sys/class/thermal/thermal_zone0/type
```

---

## 📄 Licence
Libre d'utilisation et de modification.
