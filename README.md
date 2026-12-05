# System Resources ⚡

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-purple.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20%2F%20M3-blue.svg)](https://developer.android.com/jetpack/compose)
[![Architecture](https://img.shields.io/badge/Architecture-MVVM-orange.svg)](https://developer.android.com/topic/architecture)

**System Resources** is a lightweight, modern Android performance monitor built with **Jetpack Compose** and **Material 3 Expressive UI**. It displays a customizable, semi-transparent floating overlay showing real-time hardware metrics across all apps.

---

## ✨ Features

- **⚡ Real-time Performance Overlay**:
  - ⚡ **CPU Usage**: Live CPU load percentage parsed via `/proc/stat` deltas.
  - 🎮 **GPU Usage / Freq**: Multi-SoC sysfs inspector (Adreno, Mali, MediaTek, Exynos, Tensor).
  - 🧠 **RAM**: Memory usage in GB and percentage via `ActivityManager`.
  - 🎯 **FPS**: Live rendering frame rate measured via `Choreographer` callbacks.
  - 📺 **Display**: Current screen refresh rate in Hz (`Display.mode.refreshRate`).
- **⚙️ Complete Customization**:
  - **Metric Toggles**: Individually enable or disable any metric badge.
  - **Draggable Window**: Toggle 2D touch drag gesture tracking.
  - **Opacity Slider**: Smoothly adjust overlay card transparency (20% to 100%).
- **👆 Touch Interception Dragging**:
  - Custom `DraggableFrameLayout` container intercepts touch gestures before child composables, enabling smooth 2D dragging anywhere on screen.
- **🛡️ SHA-256 In-App Updater & Reinstaller**:
  - Checks `update.json` for new releases, downloads APKs, calculates **SHA-256** checksums with `MessageDigest` for security verification, and triggers `FileProvider` package installation.
- **🧹 Automatic Task Cleanup (`onTaskRemoved`)**:
  - Swiping the app away from recent apps immediately terminates all foreground overlay tasks and releases system resources.

---

## 🏛️ MVVM Architecture & Project Structure

The project strictly follows **MVVM (Model-View-ViewModel)** design principles:

```
com.riddhiramansarkar.systemresources.com/
├── model/
│   ├── SystemStats.kt              # Hardware metrics, OverlaySettings & UpdateInfo models
│   └── SettingsRepository.kt       # Persistent SharedPreferences settings manager
├── viewmodel/
│   └── MainViewModel.kt            # Reactive StateFlow UI state, settings & update actions
├── view/
│   ├── MainActivity.kt             # Material 3 Expressive Dashboard View
│   ├── OverlayCard.kt              # Ultra-compact floating icon+unit badge View
│   └── theme/                      # Compose colors, typography & Material 3 themes
├── service/
│   ├── OverlayService.kt           # Foreground Service, WindowManager & DraggableFrameLayout
│   └── UpdateManager.kt            # APK downloader, SHA-256 validator & installer
└── monitor/
    └── SystemStatsMonitor.kt       # Hardware sampling engine (CPU, GPU, RAM, FPS, Refresh Rate)
```

---

## 🛠️ Build & Test

```bash
# Run Unit Tests (12 tests)
./gradlew app:testDebugUnitTest

# Build Debug APK
./gradlew app:assembleDebug

# Build Signed Release APK
./gradlew app:assembleRelease
```

---

## 📜 Release Payload & Checksum

- **APK File**: `release/app-release.apk`
- **Signed By**: Riddhi Raman Sarkar
- **Metadata**: [`update.json`](update.json)
