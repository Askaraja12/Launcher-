package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.bridge.ScannedAcCar
import com.example.bridge.ScannedAcTrack
import com.example.data.local.BridgeSettings
import com.example.data.model.LaunchProfileEntity
import com.example.ui.PaddockStatusUi
import com.example.ui.components.LocalAcFolderCard
import com.example.ui.components.ModeBadge
import com.example.ui.components.PcAndBridgeBottomSheet
import com.example.ui.components.QuickSettingsCard
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.CorsaRosso

@Composable
fun PaddockScreen(
    profiles: List<LaunchProfileEntity>,
    activeProfile: LaunchProfileEntity?,
    status: PaddockStatusUi,
    settings: BridgeSettings,
    onSelectProfile: (Long) -> Unit,
    onLaunchProfile: (LaunchProfileEntity) -> Unit,
    onOpenArtifacts: (LaunchProfileEntity) -> Unit,
    onRescanBridges: () -> Unit,
    onSaveHostConfig: (ip: String, mac: String, telemetryPort: Int, controllerPort: Int) -> Unit,
    onProbeHost: (ip: String, httpPort: Int, telemetryPort: Int) -> Unit,
    onSendWol: (mac: String) -> Unit,
    onOpenTelemetryTab: () -> Unit,
    onOpenWheelTab: () -> Unit,
    onFolderSelected: (Uri) -> Unit,
    onRescanFolder: () -> Unit,
    onClearFolder: () -> Unit,
    onCreateProfileFromScan: (ScannedAcCar, ScannedAcTrack) -> Unit,
    onApplyProfileToFolder: (LaunchProfileEntity) -> Unit,
    onUpdateActiveProfile: (LaunchProfileEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            onFolderSelected(uri)
        }
    }
    var showNetworkSheet by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Clean Hero Card
            item {
                HeroLaunchCard(
                    activeProfile = activeProfile,
                    hasLinkedAcFolder = settings.acFolderUri.isNotBlank(),
                    onLaunch = { activeProfile?.let(onLaunchProfile) },
                    onApplyOrExport = {
                        activeProfile?.let {
                            if (settings.acFolderUri.isNotBlank()) onApplyProfileToFolder(it) else onOpenArtifacts(it)
                        }
                    }
                )
            }

            // 2. Clean Horizontal Preset Switcher
            if (profiles.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(profiles, key = { it.id }) { profile ->
                            val selected = profile.id == activeProfile?.id
                            Surface(
                                modifier = Modifier
                                    .width(200.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onSelectProfile(profile.id) }
                                    .testTag("quick_profile_${profile.id}"),
                                color = if (selected) CarbonElevated else CarbonSurface,
                                shape = MaterialTheme.shapes.medium,
                                border = if (selected) BorderStroke(1.5.dp, CorsaRosso) else null
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = profile.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = profile.carName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${profile.targetAppEnum().displayName} • ${if (profile.fpsLock > 0) "${profile.fpsLock} FPS" else "Max FPS"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) CorsaRosso else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Local Downloaded AC Folder Card
            item {
                LocalAcFolderCard(
                    folderLabel = settings.acFolderLabel,
                    isScanning = status.isScanningFolder,
                    library = status.scannedLibrary,
                    scanError = status.folderScanError,
                    onPickFolder = { folderPickerLauncher.launch(null) },
                    onRescan = onRescanFolder,
                    onClearFolder = onClearFolder,
                    onApplyAndCreateProfile = onCreateProfileFromScan
                )
            }

            // 4. Clean Segmented Controls for FPS (30/60), Graphics, and Control Mode
            if (activeProfile != null) {
                item {
                    QuickSettingsCard(
                        profile = activeProfile,
                        onUpdateProfile = onUpdateActiveProfile
                    )
                }
            }

            // 5. Minimal Footer Row for PC Host / Bridge / Advanced Tools
            item {
                Surface(
                    onClick = { showNetworkSheet = true },
                    color = CarbonSurface,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_pc_bridge_sheet_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Dns, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Column {
                                Text("Koneksi PC, Bridge & Skrip INI", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "IP ${settings.pcHostIp} • ${status.installedBridges.count { it.isInstalled }} aplikasi terdeteksi",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(Icons.Outlined.Tune, contentDescription = "Buka pengaturan", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showNetworkSheet) {
        PcAndBridgeBottomSheet(
            status = status,
            settings = settings,
            activeProfile = activeProfile,
            onDismiss = { showNetworkSheet = false },
            onRescanBridges = onRescanBridges,
            onSaveHostConfig = onSaveHostConfig,
            onProbeHost = onProbeHost,
            onSendWol = onSendWol,
            onOpenArtifacts = onOpenArtifacts
        )
    }
}

@Composable
private fun HeroLaunchCard(
    activeProfile: LaunchProfileEntity?,
    hasLinkedAcFolder: Boolean,
    onLaunch: () -> Unit,
    onApplyOrExport: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = CarbonSurface
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_paddock_1796548548303),
                contentDescription = "Assetto Corsa Paddock",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(235.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(235.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                CarbonVoid.copy(alpha = 0.2f),
                                CarbonVoid.copy(alpha = 0.72f),
                                CarbonVoid.copy(alpha = 0.96f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ASSETTO CORSA",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    if (activeProfile != null) {
                        ModeBadge(activeProfile.modeEnum())
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = activeProfile?.name ?: "Siap Meluncur",
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (activeProfile != null) {
                    Text(
                        text = "${activeProfile.carName} • ${activeProfile.trackName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onLaunch,
                        enabled = activeProfile != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CorsaRosso,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(48.dp)
                            .testTag("hero_launch_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Mainkan", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    TextButton(
                        onClick = onApplyOrExport,
                        enabled = activeProfile != null,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hero_export_config_button")
                    ) {
                        Text(
                            text = if (hasLinkedAcFolder) "Tulis Config" else "Config INI",
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
