package com.riddhiramansarkar.systemresources.com.view

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import com.riddhiramansarkar.systemresources.com.R
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.riddhiramansarkar.systemresources.com.model.MainUiState
import com.riddhiramansarkar.systemresources.com.ui.theme.SystemResourcesTheme
import com.riddhiramansarkar.systemresources.com.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.refreshState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SystemResourcesTheme {
                val uiState by viewModel.uiState.collectAsState()

                DashboardScreen(
                    uiState = uiState,
                    onRequestOverlayPermission = { requestOverlayPermission() },
                    onRequestNotificationPermission = { requestNotificationPermission() },
                    onRequestInstallPermission = { requestInstallPermission() },
                    onToggleService = { viewModel.toggleService() },
                    onToggleCpu = { viewModel.toggleShowCpu() },
                    onToggleGpu = { viewModel.toggleShowGpu() },
                    onToggleRam = { viewModel.toggleShowRam() },
                    onToggleRefresh = { viewModel.toggleShowRefresh() },
                    onToggleNetworkSpeed = { viewModel.toggleShowNetworkSpeed() },
                    onTogglePing = { viewModel.toggleShowPing() },
                    onToggleOrientation = { viewModel.toggleOrientation() },
                    onToggleDraggable = { viewModel.toggleDraggable() },
                    onOpacityChange = { viewModel.setOpacity(it) },
                    onCheckForUpdates = { viewModel.checkForUpdates() },
                    onDownloadInstallUpdate = { url, sha ->
                        viewModel.downloadAndInstallUpdate(url, sha)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshState()
    }

    private fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun requestInstallPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestInstallPermission: () -> Unit,
    onToggleService: () -> Unit,
    onToggleCpu: () -> Unit,
    onToggleGpu: () -> Unit,
    onToggleRam: () -> Unit,
    onToggleRefresh: () -> Unit,
    onToggleNetworkSpeed: () -> Unit,
    onTogglePing: () -> Unit,
    onToggleOrientation: () -> Unit,
    onToggleDraggable: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadInstallUpdate: (String, String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.app_icon),
                            contentDescription = "App Icon",
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "System Resources",
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Service Control Banner
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (uiState.isServiceRunning) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (uiState.isServiceRunning) "Floating Overlay Active 🟢" else "Overlay Stopped 🔴",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Button(
                        onClick = onToggleService,
                        enabled = uiState.isOverlayPermissionGranted,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.isServiceRunning) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(
                            text = if (uiState.isServiceRunning) "Stop Overlay" else "Start Floating Overlay",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Floating Window Customization Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Floating Window Features",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Visible Metrics (Icon + Value):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = uiState.settings.showCpu,
                            onClick = onToggleCpu,
                            label = { Text("⚡ CPU") }
                        )
                        FilterChip(
                            selected = uiState.settings.showGpu,
                            onClick = onToggleGpu,
                            label = { Text("🎮 GPU") }
                        )
                        FilterChip(
                            selected = uiState.settings.showRam,
                            onClick = onToggleRam,
                            label = { Text("🧠 RAM") }
                        )
                        FilterChip(
                            selected = uiState.settings.showRefreshRate,
                            onClick = onToggleRefresh,
                            label = { Text("📺 Display") }
                        )
                        FilterChip(
                            selected = uiState.settings.showNetworkSpeed,
                            onClick = onToggleNetworkSpeed,
                            label = { Text("🌐 Net") }
                        )
                        FilterChip(
                            selected = uiState.settings.showPing,
                            onClick = onTogglePing,
                            label = { Text("📶 Ping") }
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Orientation Option
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Vertical Overlay",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Stack metrics vertically instead of horizontally",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.settings.isVertical,
                            onCheckedChange = { onToggleOrientation() }
                        )
                    }

                    // Dragging Option
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Draggable Window",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Drag floating menu anywhere on apps",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.settings.isDraggable,
                            onCheckedChange = { onToggleDraggable() }
                        )
                    }

                    // Opacity / Transparency Slider
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Window Opacity",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${(uiState.settings.opacity * 100).toInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = uiState.settings.opacity,
                            onValueChange = onOpacityChange,
                            valueRange = 0.2f..1.0f
                        )
                    }
                }
            }

            // Permissions Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "System Permissions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    PermissionItemRow(
                        title = "Display Over Other Apps",
                        isGranted = uiState.isOverlayPermissionGranted,
                        onGrant = onRequestOverlayPermission
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        PermissionItemRow(
                            title = "Notifications Permission",
                            isGranted = uiState.isNotificationPermissionGranted,
                            onGrant = onRequestNotificationPermission
                        )
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        PermissionItemRow(
                            title = "Install Unknown Apps",
                            isGranted = uiState.isInstallPermissionGranted,
                            onGrant = onRequestInstallPermission
                        )
                    }
                }
            }

            // GitHub Update System & SHA-256 Verification Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Updates & Reinstall (SHA-256)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    uiState.updateStatusMessage?.let { status ->
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    if (uiState.isDownloading) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onCheckForUpdates,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Check Updates")
                        }

                        val updateInfo = uiState.updateInfo
                        if (updateInfo != null && updateInfo.downloadUrl.isNotEmpty()) {
                            val context = androidx.compose.ui.platform.LocalContext.current
                            val currentVersion = try {
                                context.packageManager
                                    .getPackageInfo(context.packageName, 0)
                                    .versionName
                                    ?.toDoubleOrNull() ?: 1.0
                            } catch (_: Exception) {
                                1.0
                            }
                            val isNewer = updateInfo.versionCode > currentVersion
                            if (isNewer) {
                                Button(
                                    onClick = {
                                        onDownloadInstallUpdate(
                                            updateInfo.downloadUrl,
                                            updateInfo.sha256
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF10B981)
                                    )
                                ) {
                                    Text("Update v${updateInfo.versionCode}")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        onDownloadInstallUpdate(
                                            updateInfo.downloadUrl,
                                            updateInfo.sha256
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Reinstall v${updateInfo.versionCode}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionItemRow(
    title: String,
    isGranted: Boolean,
    onGrant: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        if (isGranted) {
            Text(
                text = "✓ Granted",
                color = Color(0xFF10B981),
                fontWeight = FontWeight.Bold
            )
        } else {
            OutlinedButton(onClick = onGrant) {
                Text("Grant")
            }
        }
    }
}
