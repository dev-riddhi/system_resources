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
            versionCode = 2,
            versionName = "1.1.0",
            apkUrl = "https://example.com/app.apk",
            sha256 = "abc123sha256",
            releaseNotes = "New features"
        )
        assertEquals(2, info.versionCode)
        assertEquals("1.1.0", info.versionName)
        assertEquals("https://example.com/app.apk", info.apkUrl)
        assertEquals("abc123sha256", info.sha256)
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
