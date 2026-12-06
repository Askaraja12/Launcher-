package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ControlScheme
import com.example.data.model.GraphicsPreset
import com.example.data.model.LaunchMode
import com.example.data.model.LaunchProfileEntity
import com.example.data.model.TargetBridgeApp
import com.example.ui.components.ModeBadge
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CorsaRosso
import com.example.ui.theme.PitAmber
import com.example.ui.theme.TelemetryCyan

@Composable
fun ProfilesScreen(
    profiles: List<LaunchProfileEntity>,
    activeProfileId: Long?,
    defaultHostIp: String,
    onSelectAndLaunch: (LaunchProfileEntity) -> Unit,
    onSaveProfile: (LaunchProfileEntity) -> Unit,
    onDeleteProfile: (Long) -> Unit,
    onTogglePin: (LaunchProfileEntity) -> Unit,
    onOpenArtifacts: (LaunchProfileEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf<LaunchMode?>(null) }
    var editingProfile by remember { mutableStateOf<LaunchProfileEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filtered = remember(profiles, selectedFilter) {
        if (selectedFilter == null) profiles else profiles.filter { it.modeEnum() == selectedFilter }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = CorsaRosso,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_profile_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Buat profil baru")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "GARASI PROFIL & PRESET",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedFilter == null,
                                    onClick = { selectedFilter = null },
                                    label = { Text("Semua (${profiles.size})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CorsaRosso.copy(alpha = 0.25f),
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                            items(LaunchMode.entries) { mode ->
                                FilterChip(
                                    selected = selectedFilter == mode,
                                    onClick = {
                                        selectedFilter = if (selectedFilter == mode) null else mode
                                    },
                                    label = { Text(mode.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CorsaRosso.copy(alpha = 0.25f),
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Surface(
                            color = CarbonSurface,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, CarbonBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Belum ada profil untuk filter ini",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Ketuk tombol + untuk menambah preset mobil, sirkuit, dan mode peluncuran baru.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { profile ->
                        ProfileDetailCard(
                            profile = profile,
                            isActive = profile.id == activeProfileId,
                            onLaunch = { onSelectAndLaunch(profile) },
                            onEdit = { editingProfile = profile },
                            onDelete = { onDeleteProfile(profile.id) },
                            onTogglePin = { onTogglePin(profile) },
                            onExport = { onOpenArtifacts(profile) }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        ProfileEditorDialog(
            initial = LaunchProfileEntity(
                name = "",
                carName = "BMW M3 E30 Group A",
                carId = "bmw_m3_e30_gra",
                trackName = "Mugello Circuit",
                trackId = "mugello",
                hostIp = defaultHostIp
            ),
            onDismiss = { showCreateDialog = false },
            onSave = {
                onSaveProfile(it)
                showCreateDialog = false
            }
        )
    }

    editingProfile?.let { target ->
        ProfileEditorDialog(
            initial = target,
            onDismiss = { editingProfile = null },
            onSave = {
                onSaveProfile(it)
                editingProfile = null
            }
        )
    }
}

@Composable
private fun ProfileDetailCard(
    profile: LaunchProfileEntity,
    isActive: Boolean,
    onLaunch: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePin: () -> Unit,
    onExport: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = if (isActive) CarbonElevated else CarbonSurface,
        shape = MaterialTheme.shapes.large,
        border = if (isActive) BorderStroke(1.5.dp, CorsaRosso) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModeBadge(profile.modeEnum())
                    if (profile.isPinned) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = "Disematkan",
                            tint = PitAmber,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Opsi profil",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    androidx.compose.material3.DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Ubah Profil & Grafik") },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Lihat / Ekspor INI & BAT") },
                            onClick = {
                                menuExpanded = false
                                onExport()
                            }
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(if (profile.isPinned) "Lepas Pin" else "Sematkan di Atas") },
                            onClick = {
                                menuExpanded = false
                                onTogglePin()
                            }
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Hapus Profil", color = Color(0xFFF87171)) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Text(
                text = profile.name,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "${profile.carName} • ${profile.trackName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${profile.targetAppEnum().displayName} • ${profile.winlatorResolution} • ${if (profile.fpsLock > 0) "${profile.fpsLock} FPS" else "Max"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TelemetryCyan
                )
                Button(
                    onClick = onLaunch,
                    colors = ButtonDefaults.buttonColors(containerColor = CorsaRosso),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("launch_profile_${profile.id}")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Mainkan", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileEditorDialog(
    initial: LaunchProfileEntity,
    onDismiss: () -> Unit,
    onSave: (LaunchProfileEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var carName by remember { mutableStateOf(initial.carName) }
    var carId by remember { mutableStateOf(initial.carId) }
    var trackName by remember { mutableStateOf(initial.trackName) }
    var trackId by remember { mutableStateOf(initial.trackId) }
    var mode by remember { mutableStateOf(initial.modeEnum()) }
    var targetApp by remember { mutableStateOf(initial.targetAppEnum()) }
    var graphics by remember { mutableStateOf(initial.graphicsEnum()) }
    var control by remember { mutableStateOf(initial.controlEnum()) }
    var hostIp by remember { mutableStateOf(initial.hostIp) }
    var resolution by remember { mutableStateOf(initial.winlatorResolution) }
    var fpsLock by remember { mutableIntStateOf(initial.fpsLock) }
    var shadowQuality by remember { mutableIntStateOf(initial.shadowQuality) }
    var aaSamples by remember { mutableIntStateOf(initial.aaSamples) }
    var reflectionFaces by remember { mutableIntStateOf(initial.reflectionFaces) }
    var smokeEnabled by remember { mutableStateOf(initial.smokeEnabled) }
    var postProcessEnabled by remember { mutableStateOf(initial.postProcessEnabled) }
    var dxvkHud by remember { mutableStateOf(initial.dxvkHud) }
    var dynarecLevel by remember { mutableIntStateOf(initial.box64DynarecLevel) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        title = {
            Text(
                text = if (initial.id == 0L) "Buat Profil Peluncuran" else "Edit Profil",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Profil (mis. Spa GT3 Night)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_profile_name")
                )
                OutlinedTextField(
                    value = carName,
                    onValueChange = { carName = it },
                    label = { Text("Nama Mobil") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = carId,
                    onValueChange = { carId = it },
                    label = { Text("ID Folder Mobil (content/cars/...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = trackName,
                    onValueChange = { trackName = it },
                    label = { Text("Nama Sirkuit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = trackId,
                    onValueChange = { trackId = it },
                    label = { Text("ID Folder Sirkuit (content/tracks/...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Mode Peluncuran", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LaunchMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m.label) }
                        )
                    }
                }

                Text("Aplikasi Target Android", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TargetBridgeApp.entries.forEach { app ->
                        FilterChip(
                            selected = targetApp == app,
                            onClick = { targetApp = app },
                            label = { Text(app.displayName) }
                        )
                    }
                }

                Text("Preset Grafis & Resolusi", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GraphicsPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = graphics == preset,
                            onClick = {
                                graphics = preset
                                resolution = preset.resolution
                                fpsLock = preset.fpsTarget
                                shadowQuality = preset.shadowRes
                                aaSamples = preset.aaSamples
                                reflectionFaces = preset.reflectionsFaces
                                smokeEnabled = preset.smokeEnabled
                                postProcessEnabled = preset.postProcess
                            },
                            label = { Text(preset.displayName) }
                        )
                    }
                }

                Text("Lock FPS (30 / 60 / Unlock)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30 to "30 FPS", 60 to "60 FPS", 0 to "Unlock").forEach { (fps, lbl) ->
                        FilterChip(
                            selected = fpsLock == fps,
                            onClick = { fpsLock = fps },
                            label = { Text(lbl) }
                        )
                    }
                }

                Text("Kontrol Game", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ControlScheme.entries.forEach { c ->
                        FilterChip(
                            selected = control == c,
                            onClick = { control = c },
                            label = { Text(c.displayName) }
                        )
                    }
                }

                OutlinedTextField(
                    value = hostIp,
                    onValueChange = { hostIp = it },
                    label = { Text("IP PC / Server (127.0.0.1 utk lokal)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = resolution,
                    onValueChange = { resolution = it },
                    label = { Text("Resolusi Target (mis. 1280x720)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tampilkan DXVK HUD (FPS)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = dxvkHud, onCheckedChange = { dxvkHud = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Box64 Dynarec StrongMem: $dynarecLevel", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(1, 2, 3).forEach { lvl ->
                            FilterChip(
                                selected = dynarecLevel == lvl,
                                onClick = { dynarecLevel = lvl },
                                label = { Text("L$lvl") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeName = name.trim().ifEmpty { "$carName @ $trackName" }
                    onSave(
                        initial.copy(
                            name = safeName,
                            carName = carName.trim().ifEmpty { "Unknown Car" },
                            carId = carId.trim().ifEmpty { "abarth500" },
                            trackName = trackName.trim().ifEmpty { "Unknown Track" },
                            trackId = trackId.trim().ifEmpty { "monza" },
                            launchMode = mode.name,
                            targetApp = targetApp.name,
                            graphicsPreset = graphics.name,
                            controlScheme = control.name,
                            hostIp = hostIp.trim().ifEmpty { "127.0.0.1" },
                            winlatorResolution = resolution.trim().ifEmpty { "1280x720" },
                            dxvkHud = dxvkHud,
                            box64DynarecLevel = dynarecLevel,
                            fpsLock = fpsLock,
                            shadowQuality = shadowQuality,
                            aaSamples = aaSamples,
                            reflectionFaces = reflectionFaces,
                            smokeEnabled = smokeEnabled,
                            postProcessEnabled = postProcessEnabled
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CorsaRosso),
                modifier = Modifier.testTag("save_profile_dialog_button")
            ) {
                Text("Simpan Profil")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
