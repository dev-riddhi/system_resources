package com.riddhiramansarkar.systemresources.com.monitor

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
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

/**
 * Monitor class responsible for sampling CPU, GPU, Memory, FPS, and Refresh Rate metrics every second.
 */
class SystemStatsMonitor(private val context: Context) {

    private val _statsFlow = MutableStateFlow(SystemStats())
    val statsFlow: StateFlow<SystemStats> = _statsFlow.asStateFlow()

    private var monitorJob: Job? = null
    private var prevCpuTotal: Long = 0L
    private var prevCpuIdle: Long = 0L

    // FPS tracking
    private var frameCount = 0
    private var currentFps = 0
    private val choreographerHandler = Handler(Looper.getMainLooper())
    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            frameCount++
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    fun startMonitoring(scope: CoroutineScope) {
        if (monitorJob != null) return

        // Start Choreographer frame callback on main thread
        choreographerHandler.post {
            Choreographer.getInstance().postFrameCallback(frameCallback)
        }

        monitorJob = scope.launch(Dispatchers.IO) {
            while (true) {
                val cpuUsage = calculateCpuUsage()
                val gpuInfo = readGpuInfo()
                val (usedRamMb, totalRamMb, memoryPercent) = readMemoryInfo()
                val refreshRate = readRefreshRate()

                // Capture and reset FPS count for the last 1 second
                currentFps = frameCount
                frameCount = 0

                val newStats = SystemStats(
                    cpuUsagePercent = cpuUsage,
                    gpuUsageInfo = gpuInfo,
                    usedMemoryMb = usedRamMb,
                    totalMemoryMb = totalRamMb,
                    memoryUsagePercent = memoryPercent,
                    fps = currentFps,
                    refreshRateHz = refreshRate
                )

                _statsFlow.value = newStats
                delay(1000L)
            }
        }
    }

    fun stopMonitoring() {
        monitorJob?.cancel()
        monitorJob = null
        choreographerHandler.post {
            Choreographer.getInstance().removeFrameCallback(frameCallback)
        }
    }

    /**
     * Calculates total CPU usage percentage by inspecting /proc/stat deltas.
     */
    private fun calculateCpuUsage(): Float {
        return try {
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

                val totalDelta = currentTotal - prevCpuTotal
                val idleDelta = currentIdle - prevCpuIdle

                prevCpuTotal = currentTotal
                prevCpuIdle = currentIdle

                if (totalDelta > 0) {
                    val usage = (totalDelta - idleDelta).toFloat() / totalDelta.toFloat() * 100f
                    usage.coerceIn(0f, 100f)
                } else {
                    0f
                }
            } else {
                0f
            }
        } catch (e: Exception) {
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
                                return "${pct.toInt()}%"
                            }
                        }
                    } else if (path.endsWith("load")) {
                        // Some devfreq load files format as "45@300000000Hz" or "45"
                        val loadStr = text.substringBefore("@").trim().removeSuffix("%")
                        val loadVal = loadStr.toFloatOrNull()
                        if (loadVal != null) {
                            return "${loadVal.toInt().coerceIn(0, 100)}%"
                        }
                    } else {
                        val cleanText = text.removeSuffix("%").trim()
                        val valLong = cleanText.toLongOrNull()
                        if (valLong != null) {
                            return if (valLong > 100_000L) {
                                "${valLong / 1_000_000L}MHz"
                            } else {
                                "${valLong.coerceIn(0L, 100L)}%"
                            }
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        return "N/A"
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
}
