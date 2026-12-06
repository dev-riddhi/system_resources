package com.riddhiramansarkar.systemresources.com.monitor

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.net.TrafficStats
import android.view.Display
import com.riddhiramansarkar.systemresources.com.model.SystemStats
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.RandomAccessFile
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Monitor class responsible for sampling CPU, GPU, Memory, and Refresh Rate metrics every second.
 */
class SystemStatsMonitor(private val context: Context) {

    private val _statsFlow = MutableStateFlow(SystemStats())
    val statsFlow: StateFlow<SystemStats> = _statsFlow.asStateFlow()

    private var monitorJob: Job? = null
    private var prevCpuTotal: Long = 0L
    private var prevCpuIdle: Long = 0L
    private var lastValidGpuInfo: String = "0%"
    private var prevRxBytes: Long = 0L
    private var prevTxBytes: Long = 0L
    private var prevNetTimeNanos: Long = 0L

    fun startMonitoring(scope: CoroutineScope) {
        if (monitorJob != null) return

        prevRxBytes = TrafficStats.getTotalRxBytes()
        prevTxBytes = TrafficStats.getTotalTxBytes()
        prevNetTimeNanos = System.nanoTime()

        monitorJob = scope.launch(Dispatchers.IO) {
            while (true) {
                val cpuUsage = calculateCpuUsage()
                val gpuInfo = readGpuInfo()
                val (usedRamMb, totalRamMb, memoryPercent) = readMemoryInfo()
                val refreshRate = readRefreshRate()
                val (downKbps, upKbps) = readNetworkSpeedKbps()
                val pingMs = measurePingMs()

                val newStats = SystemStats(
                    cpuUsagePercent = cpuUsage,
                    gpuUsageInfo = gpuInfo,
                    usedMemoryMb = usedRamMb,
                    totalMemoryMb = totalRamMb,
                    memoryUsagePercent = memoryPercent,
                    refreshRateHz = refreshRate,
                    downloadSpeedKbps = downKbps,
                    uploadSpeedKbps = upKbps,
                    pingMs = pingMs
                )

                _statsFlow.value = newStats
                delay(1000L)
            }
        }
    }

    fun stopMonitoring() {
        monitorJob?.cancel()
        monitorJob = null
    }

    /**
     * Calculates total CPU usage percentage by inspecting /proc/stat deltas,
     * falling back to per-core cpufreq scaling utilization on Android 8.0+ where /proc/stat is restricted.
     */
    private fun calculateCpuUsage(): Float {
        try {
            val reader = RandomAccessFile("/proc/stat", "r")
            val line = reader.readLine()
            reader.close()

            if (line != null && line.startsWith("cpu ")) {
                val toks = line.trim().split("\\s+".toRegex())
                // cpu user nice system idle iowait irq softirq steal
                val user = toks[1].toLong()
                val nice = toks[2].toLong()
                val system = toks[3].toLong()
                val idle = toks[4].toLong()
                val iowait = if (toks.size > 5) toks[5].toLong() else 0L
                val irq = if (toks.size > 6) toks[6].toLong() else 0L
                val softirq = if (toks.size > 7) toks[7].toLong() else 0L
                val steal = if (toks.size > 8) toks[8].toLong() else 0L

                val currentIdle = idle + iowait
                val currentTotal = user + nice + system + idle + iowait + irq + softirq + steal

                if (prevCpuTotal == 0L) {
                    prevCpuTotal = currentTotal
                    prevCpuIdle = currentIdle
                    return readCpuFreqUsageFallback()
                }

                val totalDelta = currentTotal - prevCpuTotal
                val idleDelta = currentIdle - prevCpuIdle

                prevCpuTotal = currentTotal
                prevCpuIdle = currentIdle

                if (totalDelta > 0) {
                    val usage = (totalDelta - idleDelta).toFloat() / totalDelta.toFloat() * 100f
                    return usage.coerceIn(0f, 100f)
                }
            }
        } catch (_: Exception) {
            // /proc/stat is restricted on Android 8.0+ (API 26+)
        }

        return readCpuFreqUsageFallback()
    }

    /**
     * Fallback for Android 8.0+ where /proc/stat is blocked by SELinux:
     * computes average CPU utilization from per-core scaling_cur_freq / cpuinfo_max_freq.
     */
    private fun readCpuFreqUsageFallback(): Float {
        return try {
            val coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
            var totalPct = 0f
            var readableCores = 0

            for (i in 0 until coreCount) {
                val curFile = File("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq")
                val maxFile = File("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq")
                if (curFile.exists() && curFile.canRead() && maxFile.exists() && maxFile.canRead()) {
                    val cur = curFile.readText().trim().toFloatOrNull() ?: continue
                    val max = maxFile.readText().trim().toFloatOrNull() ?: continue
                    if (max > 0f) {
                        totalPct += (cur / max) * 100f
                        readableCores++
                    }
                }
            }

            if (readableCores > 0) {
                (totalPct / readableCores).coerceIn(0f, 100f)
            } else {
                0f
            }
        } catch (_: Exception) {
            0f
        }
    }

    /**
     * Attempts to read GPU load/busy info from standard sysfs locations across Adreno, Mali,
     * MediaTek, Exynos, and Tensor SoCs. Gracefully falls back to frequency or "N/A".
     */
    private fun readGpuInfo(): String {
        val staticPaths = mutableListOf(
            "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage",
            "/sys/class/kgsl/kgsl-3d0/gpubusy",
            "/sys/kernel/gpu/gpu_busy",
            "/sys/module/ged/parameters/gpu_loading",
            "/sys/class/misc/mali0/device/utilization",
            "/sys/devices/platform/mali0/utilization",
            "/sys/class/devfreq/17000000.gpu/load",
            "/sys/class/devfreq/gpufreq/cur_freq",
            "/sys/class/kgsl/kgsl-3d0/gpuclk"
        )

        // Dynamically discover devfreq GPU nodes
        try {
            val devfreqDir = File("/sys/class/devfreq")
            if (devfreqDir.exists() && devfreqDir.isDirectory) {
                devfreqDir.listFiles()?.forEach { dir ->
                    val name = dir.name.lowercase()
                    if (name.contains("gpu") || name.contains("mali") || name.contains("kgsl") || name.contains("g3d")) {
                        staticPaths.add("${dir.absolutePath}/load")
                        staticPaths.add("${dir.absolutePath}/cur_freq")
                    }
                }
            }
        } catch (_: Exception) {}

        for (path in staticPaths) {
            try {
                val file = File(path)
                if (file.exists() && file.canRead()) {
                    val text = file.readText().trim()
                    if (text.isEmpty()) continue

                    if (path.endsWith("gpubusy")) {
                        val parts = text.split("\\s+".toRegex())
                        if (parts.size >= 2) {
                            val busy = parts[0].toFloatOrNull() ?: 0f
                            val total = parts[1].toFloatOrNull() ?: 0f
                            if (total > 0f) {
                                val pct = ((busy / total) * 100f).coerceIn(0f, 100f)
                                val result = "${pct.toInt()}%"
                                lastValidGpuInfo = result
                                return result
                            }
                        }
                    } else if (path.endsWith("load")) {
                        // Some devfreq load files format as "45@300000000Hz" or "45"
                        val loadStr = text.substringBefore("@").trim().removeSuffix("%")
                        val loadVal = loadStr.toFloatOrNull()
                        if (loadVal != null) {
                            val result = "${loadVal.toInt().coerceIn(0, 100)}%"
                            lastValidGpuInfo = result
                            return result
                        }
                    } else {
                        val cleanText = text.removeSuffix("%").trim()
                        val valLong = cleanText.toLongOrNull()
                        if (valLong != null) {
                            val result = if (valLong > 100_000L) {
                                "${valLong / 1_000_000L}MHz"
                            } else {
                                "${valLong.coerceIn(0L, 100L)}%"
                            }
                            lastValidGpuInfo = result
                            return result
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        return lastValidGpuInfo
    }

    /**
     * Reads memory usage (Used MB, Total MB, and Used %) using ActivityManager.
     */
    private fun readMemoryInfo(): Triple<Long, Long, Float> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memoryInfo)

        val totalMb = memoryInfo.totalMem / (1024 * 1024)
        val availMb = memoryInfo.availMem / (1024 * 1024)
        val usedMb = (totalMb - availMb).coerceAtLeast(0L)
        val usagePct = if (totalMb > 0) (usedMb.toFloat() / totalMb.toFloat()) * 100f else 0f

        return Triple(usedMb, totalMb, usagePct)
    }

    /**
     * Obtains the default display refresh rate in Hz.
     */
    private fun readRefreshRate(): Float {
        return try {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val defaultDisplay = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            defaultDisplay?.mode?.refreshRate ?: defaultDisplay?.refreshRate ?: 60f
        } catch (e: Exception) {
            60f
        }
    }

    /**
     * Samples total RX/TX bytes via TrafficStats and computes download/upload speed in KB/s.
     */
    private fun readNetworkSpeedKbps(): Pair<Float, Float> {
        return try {
            val nowNanos = System.nanoTime()
            val rxBytes = TrafficStats.getTotalRxBytes()
            val txBytes = TrafficStats.getTotalTxBytes()

            if (rxBytes == TrafficStats.UNSUPPORTED.toLong() || txBytes == TrafficStats.UNSUPPORTED.toLong()) {
                return 0f to 0f
            }

            val elapsedSec = ((nowNanos - prevNetTimeNanos) / 1_000_000_000.0).toFloat()
            val downKbps = if (elapsedSec > 0f && rxBytes >= prevRxBytes) {
                ((rxBytes - prevRxBytes) / 1024f) / elapsedSec
            } else 0f
            val upKbps = if (elapsedSec > 0f && txBytes >= prevTxBytes) {
                ((txBytes - prevTxBytes) / 1024f) / elapsedSec
            } else 0f

            prevRxBytes = rxBytes
            prevTxBytes = txBytes
            prevNetTimeNanos = nowNanos

            downKbps to upKbps
        } catch (_: Exception) {
            0f to 0f
        }
    }

    /**
     * Measures network latency in ms via TCP connect to 1.1.1.1:53.
     */
    private fun measurePingMs(): Int {
        return try {
            val start = System.nanoTime()
            Socket().use { socket ->
                socket.connect(InetSocketAddress("1.1.1.1", 53), 1000)
            }
            ((System.nanoTime() - start) / 1_000_000L).toInt().coerceAtLeast(1)
        } catch (_: Exception) {
            -1
        }
    }
}
