package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bridge.AcScannedLibrary
import com.example.bridge.AndroidBridgeLauncher
import com.example.bridge.LaunchArtifacts
import com.example.bridge.ScannedAcCar
import com.example.bridge.ScannedAcTrack
import com.example.data.local.BridgeSettings
import com.example.data.model.ControlScheme
import com.example.data.model.GraphicsPreset
import com.example.data.model.LaunchMode
import com.example.data.model.LaunchProfileEntity
import com.example.ui.MissingBridgePrompt
import com.example.ui.PaddockStatusUi
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.CorsaRosso
import com.example.ui.theme.CorsaRossoContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PitAmber
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.theme.TelemetryEmeraldContainer

@Composable
fun ModeBadge(mode: LaunchMode, modifier: Modifier = Modifier) {
    val (bg, fg) = when (mode) {
        LaunchMode.PC_STREAMING -> CorsaRossoContainer to Color(0xFFFFB4C0)
        LaunchMode.WINLATOR_CONTAINER -> Color(0xFF3A280A) to Color(0xFFFDE68A)
        LaunchMode.CONTENT_MANAGER_URI -> Color(0xFF0A3040) to Color(0xFFA5F3FC)
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = mode.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun CleanSegmentedRow(
    title: String,
    options: List<Pair<String, Boolean>>,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            color = CarbonVoid,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEachIndexed { index, (label, selected) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) CorsaRosso else Color.Transparent)
                            .clickable { onSelectIndex(index) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuickSettingsCard(
    profile: LaunchProfileEntity,
    onUpdateProfile: (LaunchProfileEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val fpsOptions = listOf(30, 60, 0)
    val gfxOptions = listOf(
        GraphicsPreset.WINLATOR_540P to "Low",
        GraphicsPreset.WINLATOR_720P to "Med",
        GraphicsPreset.BALANCED_900P to "High",
        GraphicsPreset.ULTRA_STREAM to "Ultra"
    )
    val controlOptions = listOf(
        ControlScheme.TOUCH_WHEEL to "Setir",
        ControlScheme.TOUCH_BUTTONS to "Tombol",
        ControlScheme.ANALOG_SLIDER to "Analog",
        ControlScheme.GYRO_WHEEL to "Gyro"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CarbonSurface,
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Grafik, FPS & Kontrol",
                style = MaterialTheme.typography.titleLarge
            )

            CleanSegmentedRow(
                title = "Lock FPS",
                options = fpsOptions.map { fps ->
                    val label = if (fps == 0) "Unlock" else "$fps FPS"
                    label to (profile.fpsLock == fps)
                },
                onSelectIndex = { idx ->
                    onUpdateProfile(profile.copy(fpsLock = fpsOptions[idx]))
                }
            )

            CleanSegmentedRow(
                title = "Kualitas Grafik (${profile.winlatorResolution})",
                options = gfxOptions.map { (preset, shortLabel) ->
                    shortLabel to (profile.graphicsEnum() == preset)
                },
                onSelectIndex = { idx ->
                    val preset = gfxOptions[idx].first
                    onUpdateProfile(
                        profile.copy(
                            graphicsPreset = preset.name,
                            winlatorResolution = preset.resolution,
                            fpsLock = preset.fpsTarget,
                            shadowQuality = preset.shadowRes,
                            aaSamples = preset.aaSamples,
                            reflectionFaces = preset.reflectionsFaces,
                            smokeEnabled = preset.smokeEnabled,
                            postProcessEnabled = preset.postProcess
                        )
                    )
                }
            )

            CleanSegmentedRow(
                title = "Gaya Kontrol",
                options = controlOptions.map { (scheme, shortLabel) ->
                    shortLabel to (profile.controlEnum() == scheme)
                },
                onSelectIndex = { idx ->
                    onUpdateProfile(profile.copy(controlScheme = controlOptions[idx].first.name))
                }
            )
        }
    }
}

@Composable
fun LocalAcFolderCard(
    folderLabel: String,
    isScanning: Boolean,
    library: AcScannedLibrary?,
    scanError: String?,
    onPickFolder: () -> Unit,
    onRescan: () -> Unit,
    onClearFolder: () -> Unit,
    onApplyAndCreateProfile: (ScannedAcCar, ScannedAcTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCarIndex by remember(library?.cars) { mutableIntStateOf(0) }
    var selectedTrackIndex by remember(library?.tracks) { mutableIntStateOf(0) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CarbonSurface,
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = if (library?.isValidAcRoot == true) TelemetryEmeraldContainer else CarbonElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.FolderOpen,
                                contentDescription = null,
                                tint = if (library?.isValidAcRoot == true) TelemetryEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (folderLabel.isNotBlank()) folderLabel else "Folder Game Assetto Corsa",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                isScanning -> "Memindai file game..."
                                library != null -> "${library.cars.size} mobil • ${library.tracks.size} sirkuit" + if (library.hasAcsExe) " • acs.exe siap" else ""
                                else -> "Pilih folder AC yang Anda unduh di HP"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (library?.isValidAcRoot == true) TelemetryEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = onPickFolder,
                    enabled = !isScanning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (folderLabel.isBlank()) CorsaRosso else CarbonElevated,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("pick_ac_folder_button")
                ) {
                    Text(if (folderLabel.isBlank()) "Pilih Folder" else "Ganti", maxLines = 1)
                }
            }

            if (scanError != null) {
                Text(
                    text = scanError,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFCA5A5)
                )
            }

            if (library != null && library.cars.isNotEmpty() && library.tracks.isNotEmpty()) {
                val currentCar = library.cars.getOrElse(selectedCarIndex) { library.cars.first() }
                val currentTrack = library.tracks.getOrElse(selectedTrackIndex) { library.tracks.first() }

                HorizontalDivider(color = CarbonBorder.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { selectedCarIndex = (selectedCarIndex + 1) % library.cars.size },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cycle_scanned_car_button")
                    ) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(currentCar.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { selectedTrackIndex = (selectedTrackIndex + 1) % library.tracks.size },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cycle_scanned_track_button")
                    ) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(currentTrack.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onApplyAndCreateProfile(currentCar, currentTrack) },
                        colors = ButtonDefaults.buttonColors(containerColor = TelemetryEmerald, contentColor = CarbonVoid),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("create_profile_from_scan_button")
                    ) {
                        Text("Pakai Mobil & Sirkuit Ini", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    TextButton(onClick = onRescan, enabled = !isScanning) {
                        Text("Scan")
                    }
                    TextButton(onClick = onClearFolder, enabled = !isScanning) {
                        Text("Hapus")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PcAndBridgeBottomSheet(
    status: PaddockStatusUi,
    settings: BridgeSettings,
    activeProfile: LaunchProfileEntity?,
    onDismiss: () -> Unit,
    onRescanBridges: () -> Unit,
    onSaveHostConfig: (ip: String, mac: String, telemetryPort: Int, controllerPort: Int) -> Unit,
    onProbeHost: (ip: String, httpPort: Int, telemetryPort: Int) -> Unit,
    onSendWol: (mac: String) -> Unit,
    onOpenArtifacts: (LaunchProfileEntity) -> Unit
) {
    var ipInput by remember(settings.pcHostIp) { mutableStateOf(settings.pcHostIp) }
    var macInput by remember(settings.pcMacAddress) { mutableStateOf(settings.pcMacAddress) }
    var httpPortInput by remember(activeProfile?.serverHttpPort) {
        mutableStateOf((activeProfile?.serverHttpPort ?: 8081).toString())
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Koneksi PC, Bridge & Config", style = MaterialTheme.typography.headlineMedium)

            // Detected Bridges compact list
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Aplikasi Pendamping Android", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onRescanBridges) { Text("Scan Ulang") }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                status.installedBridges.forEach { info ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CarbonElevated, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${info.app.displayName} (${info.app.category})", style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(if (info.isInstalled) TelemetryEmerald else Color(0xFF475569), CircleShape)
                            )
                            Text(
                                text = if (info.isInstalled) "Terpasang" else "Belum ada",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (info.isInstalled) TelemetryEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = CarbonBorder.copy(alpha = 0.5f))

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Dns, contentDescription = null, tint = TelemetryCyan)
                Text("Host PC & Wake-on-LAN", style = MaterialTheme.typography.titleMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = ipInput,
                    onValueChange = { ipInput = it },
                    label = { Text("IP PC / Server") },
                    singleLine = true,
                    modifier = Modifier.weight(1.7f)
                )
                OutlinedTextField(
                    value = httpPortInput,
                    onValueChange = { httpPortInput = it.filter(Char::isDigit) },
                    label = { Text("Port") },
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
            }
            OutlinedTextField(
                value = macInput,
                onValueChange = { macInput = it },
                label = { Text("MAC Address PC (WoL)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onSaveHostConfig(ipInput, macInput, settings.telemetryPort, settings.controllerUdpPort) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Simpan", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onProbeHost(ipInput, httpPortInput.toIntOrNull() ?: 8081, settings.telemetryPort) },
                    enabled = !status.isProbingHost,
                    modifier = Modifier.weight(1f)
                ) {
                    if (status.isProbingHost) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cek Host", maxLines = 1)
                    }
                }
                Button(
                    onClick = { onSendWol(macInput) },
                    enabled = macInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = PitAmber, contentColor = CarbonVoid),
                    modifier = Modifier.weight(0.9f)
                ) {
                    Icon(Icons.Outlined.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("WoL", maxLines = 1)
                }
            }

            if (status.wolMessage != null) {
                Text(status.wolMessage, style = MaterialTheme.typography.labelSmall, color = PitAmber)
            }
            status.hostProbeResult?.let { probe ->
                Text(
                    text = if (probe.reachable) "Host aktif • ${probe.detail}" else "Tidak terjangkau • ${probe.detail}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (probe.reachable) TelemetryEmerald else Color(0xFFFCA5A5)
                )
            }
            status.serverInfo?.let { srv ->
                Text(
                    text = "AC Server: ${srv.name} (${srv.clients}/${srv.maxClients}) • ${srv.track}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (activeProfile != null) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenArtifacts(activeProfile)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Lihat / Ekspor Skrip BAT, video.ini, race.ini & controls.ini")
                }
            }
        }
    }
}

@Composable
fun MissingBridgeDialog(
    prompt: MissingBridgePrompt,
    onDismiss: () -> Unit,
    onExportConfigInstead: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        icon = {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = PitAmber,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = "${prompt.app.displayName} Belum Terpasang",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Untuk menjalankan Assetto Corsa dari Android pada profil \"${prompt.profileName}\", pasang ${prompt.app.displayName} terlebih dahulu.",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "APK ini menyiapkan folder game, konfigurasi grafik/FPS, dan kontrol; eksekusi file Windows .exe dijalankan lewat Winlator/GameHub atau PC Stream.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    AndroidBridgeLauncher.openExternalUrl(context, prompt.storeUrl)
                    onDismiss()
                },
                modifier = Modifier.testTag("install_bridge_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CorsaRosso)
            ) {
                Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Unduh ${prompt.app.displayName}")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = {
                    onDismiss()
                    onExportConfigInstead()
                }) {
                    Text("Ekspor Config")
                }
                TextButton(onClick = onDismiss) {
                    Text("Tutup")
                }
            }
        }
    )
}

@Composable
fun ArtifactsExporterDialog(
    profile: LaunchProfileEntity,
    artifacts: LaunchArtifacts,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var feedbackText by remember { mutableStateOf<String?>(null) }

    val tabs = listOf("bat", "video.ini", "race.ini", "controls", "URI")
    val currentFileName = when (selectedTab) {
        0 -> "launch_ac_${profile.trackId}.bat"
        1 -> "video.ini"
        2 -> "race.ini"
        3 -> "controls.ini"
        else -> "ac_links.txt"
    }
    val currentContent = when (selectedTab) {
        0 -> artifacts.launchScriptBat
        1 -> artifacts.videoIni
        2 -> artifacts.raceIni
        3 -> artifacts.controlsIni
        else -> "Content Manager URI:\n${artifacts.acManagerUri}\n\nSteam Run URI:\n${artifacts.steamUri}"
    }

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(currentContent.toByteArray(Charsets.UTF_8))
                }
                feedbackText = "Disimpan ke $currentFileName"
            }.onFailure {
                feedbackText = "Gagal menyimpan: ${it.localizedMessage}"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Config & Skrip AC",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Tutup")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = CarbonElevated,
                    contentColor = CorsaRosso
                ) {
                    tabs.forEachIndexed { index, label ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = {
                                selectedTab = index
                                feedbackText = null
                            },
                            text = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
                Surface(
                    color = CarbonVoid,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 250.dp)
                ) {
                    Text(
                        text = currentContent,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = TelemetryCyan,
                        modifier = Modifier
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
                if (feedbackText != null) {
                    Text(
                        text = feedbackText!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = TelemetryEmerald,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(currentContent))
                            feedbackText = "Disalin ke clipboard"
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Salin", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { AndroidBridgeLauncher.shareTextConfig(context, currentFileName, currentContent) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bagikan", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { saveLauncher.launch(currentFileName) },
                colors = ButtonDefaults.buttonColors(containerColor = CorsaRosso)
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Simpan")
            }
        }
    )
}
