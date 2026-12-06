package com.riddhiramansarkar.systemresources.com.model

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Repository providing persistent storage and reactivity for OverlaySettings.
 */
class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("overlay_settings_prefs", Context.MODE_PRIVATE)

    private val _settingsFlow = MutableStateFlow(loadSettings())
    val settingsFlow: StateFlow<OverlaySettings> = _settingsFlow.asStateFlow()

    private fun loadSettings(): OverlaySettings {
        return OverlaySettings(
            showCpu = prefs.getBoolean(KEY_SHOW_CPU, true),
            showGpu = prefs.getBoolean(KEY_SHOW_GPU, true),
            showRam = prefs.getBoolean(KEY_SHOW_RAM, true),
            showRefreshRate = prefs.getBoolean(KEY_SHOW_REFRESH, true),
            showNetworkSpeed = prefs.getBoolean(KEY_SHOW_NET_SPEED, true),
            showPing = prefs.getBoolean(KEY_SHOW_PING, true),
            isVertical = prefs.getBoolean(KEY_IS_VERTICAL, false),
            isDraggable = prefs.getBoolean(KEY_IS_DRAGGABLE, true),
            opacity = prefs.getFloat(KEY_OPACITY, 0.8f)
        )
    }

    fun updateSettings(transform: (OverlaySettings) -> OverlaySettings) {
        _settingsFlow.update { current ->
            val updated = transform(current)
            prefs.edit()
                .putBoolean(KEY_SHOW_CPU, updated.showCpu)
                .putBoolean(KEY_SHOW_GPU, updated.showGpu)
                .putBoolean(KEY_SHOW_RAM, updated.showRam)
                .putBoolean(KEY_SHOW_REFRESH, updated.showRefreshRate)
                .putBoolean(KEY_SHOW_NET_SPEED, updated.showNetworkSpeed)
                .putBoolean(KEY_SHOW_PING, updated.showPing)
                .putBoolean(KEY_IS_VERTICAL, updated.isVertical)
                .putBoolean(KEY_IS_DRAGGABLE, updated.isDraggable)
                .putFloat(KEY_OPACITY, updated.opacity)
                .apply()
            updated
        }
    }

    companion object {
        private const val KEY_SHOW_CPU = "show_cpu"
        private const val KEY_SHOW_GPU = "show_gpu"
        private const val KEY_SHOW_RAM = "show_ram"
        private const val KEY_SHOW_REFRESH = "show_refresh"
        private const val KEY_SHOW_NET_SPEED = "show_net_speed"
        private const val KEY_SHOW_PING = "show_ping"
        private const val KEY_IS_VERTICAL = "is_vertical"
        private const val KEY_IS_DRAGGABLE = "is_draggable"
        private const val KEY_OPACITY = "opacity"
    }
}
