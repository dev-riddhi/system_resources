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
    val refreshRateHz: Float = 60f,
    val downloadSpeedKbps: Float = 0f,
    val uploadSpeedKbps: Float = 0f,
    val pingMs: Int = -1
)

/**
 * Customization settings for the floating overlay window.
 */
data class OverlaySettings(
    val showCpu: Boolean = true,
    val showGpu: Boolean = true,
    val showRam: Boolean = true,
    val showRefreshRate: Boolean = true,
    val showNetworkSpeed: Boolean = true,
    val showPing: Boolean = true,
    val isVertical: Boolean = false,
    val isDraggable: Boolean = true,
    val opacity: Float = 0.8f
)

/**
 * Release payload metadata from update.json.
 */
data class UpdateInfo(
    val packageName: String = "",
    val name: String = "",
    val description: String = "",
    val versionCode: Double = 1.0,
    val sha256: String = "",
    val iconUrl: String = "",
    val downloadUrl: String = "",
    val releaseNotes: String = ""
)

/**
 * UI State for the main control dashboard.
 */
data class MainUiState(
    val isOverlayPermissionGranted: Boolean = false,
    val isNotificationPermissionGranted: Boolean = false,
    val isInstallPermissionGranted: Boolean = false,
    val isServiceRunning: Boolean = false,
    val settings: OverlaySettings = OverlaySettings(),
    val updateInfo: UpdateInfo? = null,
    val isDownloading: Boolean = false,
    val updateStatusMessage: String? = null
)
