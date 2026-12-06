package com.riddhiramansarkar.systemresources.com.viewmodel

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.riddhiramansarkar.systemresources.com.model.MainUiState
import com.riddhiramansarkar.systemresources.com.model.OverlaySettings
import com.riddhiramansarkar.systemresources.com.model.SettingsRepository
import com.riddhiramansarkar.systemresources.com.service.OverlayService
import com.riddhiramansarkar.systemresources.com.service.UpdateManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel managing the dashboard UI state, settings customization, updates & installation.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val updateManager = UpdateManager()

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            OverlayService.isRunningFlow.collect { isRunning ->
                _uiState.update { it.copy(isServiceRunning = isRunning) }
            }
        }
        refreshState()
    }

    fun refreshState() {
        val context: Context = getApplication()
        val canDrawOverlay = Settings.canDrawOverlays(context)

        val notificationGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val canRequestInstalls = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

        _uiState.update {
            it.copy(
                isOverlayPermissionGranted = canDrawOverlay,
                isNotificationPermissionGranted = notificationGranted,
                isInstallPermissionGranted = canRequestInstalls,
                isServiceRunning = OverlayService.isServiceRunning
            )
        }
    }

    fun toggleService() {
        val context: Context = getApplication()
        val intent = Intent(context, OverlayService::class.java)

        if (OverlayService.isServiceRunning) {
            context.stopService(intent)
        } else {
            if (_uiState.value.isOverlayPermissionGranted) {
                ContextCompat.startForegroundService(context, intent)
            }
        }
        refreshState()
    }

    // Settings Mutators
    fun updateSettings(transform: (OverlaySettings) -> OverlaySettings) {
        settingsRepository.updateSettings(transform)
    }

    fun toggleShowCpu() = updateSettings { it.copy(showCpu = !it.showCpu) }
    fun toggleShowGpu() = updateSettings { it.copy(showGpu = !it.showGpu) }
    fun toggleShowRam() = updateSettings { it.copy(showRam = !it.showRam) }
    fun toggleShowRefresh() = updateSettings { it.copy(showRefreshRate = !it.showRefreshRate) }
    fun toggleShowNetworkSpeed() = updateSettings { it.copy(showNetworkSpeed = !it.showNetworkSpeed) }
    fun toggleShowPing() = updateSettings { it.copy(showPing = !it.showPing) }
    fun toggleOrientation() = updateSettings { it.copy(isVertical = !it.isVertical) }
    fun toggleDraggable() = updateSettings { it.copy(isDraggable = !it.isDraggable) }
    fun setOpacity(opacity: Float) = updateSettings { it.copy(opacity = opacity) }

    // Update & SHA256 Reinstall Actions
    fun checkForUpdates() {
        viewModelScope.launch {
            _uiState.update { it.copy(updateStatusMessage = "Checking GitHub for updates...") }
            val result = updateManager.fetchUpdateInfo()
            result.onSuccess { info ->
                _uiState.update {
                    it.copy(
                        updateInfo = info,
                        updateStatusMessage = "Latest version v${info.versionCode} found."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(updateStatusMessage = "Check failed: ${err.localizedMessage ?: "Unknown error"}")
                }
            }
        }
    }

    fun downloadAndInstallUpdate(url: String, expectedSha256: String) {
        if (url.isBlank()) {
            _uiState.update { it.copy(updateStatusMessage = "No valid update URL available.") }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloading = true,
                    updateStatusMessage = "Starting download..."
                )
            }

            val result = updateManager.downloadAndVerifyApk(
                context = getApplication(),
                apkUrl = url,
                expectedSha256 = expectedSha256,
                onStatus = { status ->
                    _uiState.update { it.copy(updateStatusMessage = status) }
                }
            )

            result.onSuccess { apkFile ->
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        updateStatusMessage = "SHA-256 Verified! Launching Installer..."
                    )
                }
                updateManager.installApk(getApplication(), apkFile)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        updateStatusMessage = "Error: ${err.message}"
                    )
                }
            }
        }
    }
}
