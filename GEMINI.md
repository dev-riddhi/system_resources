# System Resources - Android Floating Monitor Overlay

System Resources is a lightweight Android application built with **Jetpack Compose** and **Material 3 Expressive UI** that displays real-time hardware performance metrics (CPU, GPU, RAM, FPS, and Display Refresh Rate) in a customizable, semi-transparent floating overlay.

---

## 🏛️ MVVM Architecture & Directory Layout

The application strictly follows the **MVVM (Model-View-ViewModel)** design pattern across modularized packages:

```
com.riddhiramansarkar.systemresources.com/
├── model/
│   ├── SystemStats.kt              # Metrics, OverlaySettings & UpdateInfo data models
│   └── SettingsRepository.kt       # Persistent SharedPreferences settings repository
├── viewmodel/
│   └── MainViewModel.kt            # StateFlow UI state, settings & updater actions
├── view/
│   ├── MainActivity.kt             # Material 3 Expressive Dashboard View
│   ├── OverlayCard.kt              # Ultra-compact floating icon+unit badge View
│   └── theme/                      # Compose Material 3 color & theme definitions
├── service/
│   ├── OverlayService.kt           # Foreground Service managing WindowManager & dragging
│   └── UpdateManager.kt            # APK download, SHA-256 verification & installer
└── monitor/
    └── SystemStatsMonitor.kt       # Hardware & performance sampling engine
```

---

## ✨ Key Features

1. **Floating Window Customization**:
   - **Visible Metrics**: Individually toggle CPU (⚡), GPU (🎮), RAM (🧠), FPS (🎯), and Refresh Rate (📺).
   - **Minimalist Icon+Unit Display**: Ultra-compact badges (e.g. `⚡45%`, `🎮30%`, `🧠3.2G`, `🎯60`, `📺120Hz`).
   - **Draggable Window Toggle**: Enable or disable 2D touch dragging across applications.
   - **Opacity Control**: Adjust floating window transparency from 20% to 100%.

2. **Task Removal Lifecycle (`onTaskRemoved`)**:
   - Configured with `stopWithTask="true"`.
   - Swiping the app away from recent apps immediately terminates all foreground and background overlay tasks.

3. **In-App Update & Reinstall System (SHA-256)**:
   - Fetches release metadata from `update.json` using the unified app store schema (`packageName`, `name`, `description`, decimal `versionCode`, `sha256`, `iconUrl`, `downloadUrl`, `releaseNotes`).
   - Uses a decimal-parsable `versionCode` (e.g. `1.0`, `1.1`) derived from the project's `versionName`.
   - Calculates **SHA-256** checksum via `MessageDigest` before launching `FileProvider` package installation.
   - Supports forced reinstallation of the active release version.

   **`update.json` Structure**:
   ```json
   {
     "packageName": "com.riddhiramansarkar.systemresources.com",
     "name": "System Resources",
     "description": "Lightweight Android floating overlay displaying real-time CPU, GPU, RAM, FPS, and Display Refresh Rate metrics.",
     "versionCode": 1.0,
     "sha256": "<sha256-checksum>",
     "iconUrl": "<icon-url>",
     "downloadUrl": "<apk-download-url>",
     "releaseNotes": "<release-notes>"
   }
   ```

---

## 🛠️ Build Commands

```bash
# Build Debug APK
./gradlew app:assembleDebug

# Build Release APK
./gradlew app:assembleRelease
```

---

## 🚀 Git Release Push Workflow

Every time a **git release push** is requested:
1. Build the release APK (`./gradlew app:assembleRelease`).
2. Create or update `build/update.json` with values based on the current changes (`versionCode` as decimal from `versionName`, `sha256` checksum of `app-release.apk`, `downloadUrl`, and `releaseNotes`).
3. Keep all `build/` folder files out of GitHub (ignored via `.gitignore`).
4. Publish the GitHub release (`gh release create <tag> app/build/outputs/apk/release/app-release.apk build/update.json ...`) with both the release APK and `build/update.json` attached.
