package com.riddhiramansarkar.systemresources.com.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.riddhiramansarkar.systemresources.com.model.OverlaySettings
import com.riddhiramansarkar.systemresources.com.model.SystemStats

/**
 * Ultra-compact floating overlay badge showing minimal icon + unit metrics.
 */
@Composable
fun OverlayCard(
    stats: SystemStats,
    settings: OverlaySettings,
    modifier: Modifier = Modifier
) {
    val bgAlpha = settings.opacity.coerceIn(0.1f, 1.0f)

    val hasAnyVisible = settings.showCpu || settings.showGpu || settings.showRam || settings.showFps || settings.showRefreshRate

    Surface(
        modifier = modifier
            .wrapContentSize()
            .border(
                border = BorderStroke(1.dp, Color(0x40FFFFFF)),
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF111827).copy(alpha = bgAlpha),
        tonalElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!hasAnyVisible) {
                CompactBadge(
                    icon = "⚙️",
                    value = "Stats",
                    color = Color(0xFF9CA3AF)
                )
            } else {
                if (settings.showCpu) {
                    CompactBadge(
                        icon = "⚡",
                        value = "${stats.cpuUsagePercent.toInt()}%",
                        color = getCpuColor(stats.cpuUsagePercent)
                    )
                }
                if (settings.showGpu) {
                    CompactBadge(
                        icon = "🎮",
                        value = stats.gpuUsageInfo,
                        color = Color(0xFF38BDF8)
                    )
                }
                if (settings.showRam) {
                    val ramGb = String.format(java.util.Locale.US, "%.1fG", stats.usedMemoryMb / 1024f)
                    CompactBadge(
                        icon = "🧠",
                        value = ramGb,
                        color = getRamColor(stats.memoryUsagePercent)
                    )
                }
                if (settings.showFps) {
                    CompactBadge(
                        icon = "🎯",
                        value = "${stats.fps}",
                        color = Color(0xFF4ADE80)
                    )
                }
                if (settings.showRefreshRate) {
                    CompactBadge(
                        icon = "📺",
                        value = "${stats.refreshRateHz.toInt()}Hz",
                        color = Color(0xFFA78BFA)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactBadge(
    icon: String,
    value: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = icon,
            fontSize = 10.sp
        )
        Text(
            text = value,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

private fun getCpuColor(cpuPercent: Float): Color {
    return when {
        cpuPercent > 80f -> Color(0xFFEF4444)
        cpuPercent > 50f -> Color(0xFFF59E0B)
        else -> Color(0xFF10B981)
    }
}

private fun getRamColor(ramPercent: Float): Color {
    return when {
        ramPercent > 85f -> Color(0xFFEF4444)
        ramPercent > 65f -> Color(0xFFF59E0B)
        else -> Color(0xFF10B981)
    }
}
