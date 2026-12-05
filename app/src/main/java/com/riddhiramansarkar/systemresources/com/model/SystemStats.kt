package com.riddhiramansarkar.systemresources.com.model

/**
 * Data class representing real-time hardware & system metrics.
 */
data class SystemStats(
    val cpuUsagePercent: Float = 0f,
    val gpuUsageInfo: String = "N/A",
    val usedMemoryMb: Long = 0L,
    val totalMemoryMb: Long = 0L,
    val memoryUsagePercent: Float = 0f,
    val fps: Int = 0,
    val refreshRateHz: Float = 60f
)

/**
 * Customization settings for the floating overlay window.
 */
data class OverlaySettings(
    val showCpu: Boolean = true,
    val showGpu: Boolean = true,
    val showRam: Boolean = true,
    val showFps: Boolean = true,
    val showRefreshRate: Boolean = true,
    val isDraggable: Boolean = true,
    val opacity: Float = 0.8f
)

/**
 * Release payload metadata from update.json.
 */
data class UpdateInfo(
    val versionCode: Int = 1,
    val versionName: String = "1.0.0",
    val apkUrl: String = "",
    val sha256: String = "",
    val releaseNotes: String = ""
)

/**
 * UI State for the main control dashboard.
 */
data class MainUiState(
    val isOverlayPermissionGranted: Boolean = false,
    val isNotificationPermissionGranted: Boolean = false,
    val isServiceRunning: Boolean = false,
    val settings: OverlaySettings = OverlaySettings(),
    val updateInfo: UpdateInfo? = null,
    val isDownloading: Boolean = false,
    val updateStatusMessage: String? = null
)
