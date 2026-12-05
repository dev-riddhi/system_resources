package com.riddhiramansarkar.systemresources.com

import com.riddhiramansarkar.systemresources.com.model.MainUiState
import com.riddhiramansarkar.systemresources.com.model.OverlaySettings
import com.riddhiramansarkar.systemresources.com.model.SystemStats
import com.riddhiramansarkar.systemresources.com.model.UpdateInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemStatsTest {

    @Test
    fun testDefaultOverlaySettings() {
        val settings = OverlaySettings()
        assertTrue(settings.showCpu)
        assertTrue(settings.showGpu)
        assertTrue(settings.showRam)
        assertTrue(settings.showFps)
        assertTrue(settings.showRefreshRate)
        assertTrue(settings.isDraggable)
        assertEquals(0.8f, settings.opacity, 0.001f)
    }

    @Test
    fun testCustomOverlaySettings() {
        val settings = OverlaySettings(
            showCpu = false,
            showGpu = true,
            showRam = false,
            showFps = true,
            showRefreshRate = false,
            isDraggable = false,
            opacity = 0.5f
        )
        assertFalse(settings.showCpu)
        assertTrue(settings.showGpu)
        assertFalse(settings.showRam)
        assertTrue(settings.showFps)
        assertFalse(settings.showRefreshRate)
        assertFalse(settings.isDraggable)
        assertEquals(0.5f, settings.opacity, 0.001f)
    }

    @Test
    fun testSystemStatsData() {
        val stats = SystemStats(
            cpuUsagePercent = 45.5f,
            gpuUsageInfo = "35%",
            usedMemoryMb = 3200L,
            totalMemoryMb = 8000L,
            memoryUsagePercent = 40f,
            fps = 60,
            refreshRateHz = 120f
        )
        assertEquals(45.5f, stats.cpuUsagePercent, 0.001f)
        assertEquals("35%", stats.gpuUsageInfo)
        assertEquals(3200L, stats.usedMemoryMb)
        assertEquals(8000L, stats.totalMemoryMb)
        assertEquals(40f, stats.memoryUsagePercent, 0.001f)
        assertEquals(60, stats.fps)
        assertEquals(120f, stats.refreshRateHz, 0.001f)
    }

    @Test
    fun testUpdateInfoData() {
        val info = UpdateInfo(
            packageName = "com.riddhiramansarkar.systemresources.com",
            name = "System Resources",
            description = "Real-time hardware monitor",
            versionCode = 1.1,
            sha256 = "abc123sha256",
            iconUrl = "https://example.com/icon.png",
            downloadUrl = "https://example.com/app.apk",
            releaseNotes = "New features"
        )
        assertEquals("com.riddhiramansarkar.systemresources.com", info.packageName)
        assertEquals("System Resources", info.name)
        assertEquals("Real-time hardware monitor", info.description)
        assertEquals(1.1, info.versionCode, 0.001)
        assertEquals("abc123sha256", info.sha256)
        assertEquals("https://example.com/icon.png", info.iconUrl)
        assertEquals("https://example.com/app.apk", info.downloadUrl)
        assertEquals("New features", info.releaseNotes)
    }

    @Test
    fun testMainUiStateDefaults() {
        val state = MainUiState()
        assertFalse(state.isOverlayPermissionGranted)
        assertFalse(state.isNotificationPermissionGranted)
        assertFalse(state.isServiceRunning)
        assertFalse(state.isDownloading)
    }

    @Test
    fun testSystemStatsDefaults() {
        val stats = SystemStats()
        assertEquals(0f, stats.cpuUsagePercent, 0.001f)
        assertEquals("N/A", stats.gpuUsageInfo)
        assertEquals(0L, stats.usedMemoryMb)
        assertEquals(0L, stats.totalMemoryMb)
        assertEquals(0f, stats.memoryUsagePercent, 0.001f)
        assertEquals(0, stats.fps)
        assertEquals(60f, stats.refreshRateHz, 0.001f)
    }

    @Test
    fun testOverlaySettingsCopy() {
        val original = OverlaySettings()
        val updated = original.copy(showCpu = false, opacity = 0.2f)
        assertFalse(updated.showCpu)
        assertTrue(updated.showGpu)
        assertEquals(0.2f, updated.opacity, 0.001f)
    }
}
