package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.SensorsOff
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.bridge.GyroWheelState
import com.example.data.local.BridgeSettings
import com.example.data.model.ControlScheme
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.CorsaRosso
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PitAmber
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TelemetryEmerald
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GyroWheelScreen(
    wheelState: GyroWheelState,
    settings: BridgeSettings,
    onSelectControlScheme: (ControlScheme) -> Unit,
    onScanGamepads: () -> Unit,
    onToggleSensor: (Boolean) -> Unit,
    onRecenter: () -> Unit,
    onSetManualSteer: (Float) -> Unit,
    onSetThrottle: (Float) -> Unit,
    onSetBrake: (Float) -> Unit,
    onSetHandbrake: (Boolean) -> Unit,
    onShiftGear: (Int) -> Unit,
    onToggleHeadlights: () -> Unit,
    onCycleCamera: () -> Unit,
    onResetCar: () -> Unit,
    onUpdateCalibration: (lockDegrees: Float, sensitivity: Float, haptic: Boolean) -> Unit,
    onToggleUdpBroadcast: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var lockDeg by remember(settings.wheelLockDegrees) { mutableFloatStateOf(settings.wheelLockDegrees) }
    var sensitivity by remember(settings.gyroSensitivity) { mutableFloatStateOf(settings.gyroSensitivity) }
    var haptic by remember(settings.hapticFeedback) { mutableStateOf(settings.hapticFeedback) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            onToggleSensor(false)
            onToggleUdpBroadcast(false)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Clean Full-Screen-Like Racing Cockpit Surface
            Surface(
                color = CarbonSurface,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF172030),
                                    Color(0xFF0E131C),
                                    Color(0xFF080B11)
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    // Top Row: Left Utility Strip + Right Shifter
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HudTopIcon(
                                icon = Icons.Outlined.Pause,
                                label = "Pengaturan Kontrol",
                                active = showSettingsSheet,
                                onClick = { showSettingsSheet = true },
                                testTag = "hud_pause_menu"
                            )
                            HudTopIcon(
                                icon = Icons.Outlined.PhotoCamera,
                                label = "Kamera ${wheelState.cameraIndex + 1}",
                                active = false,
                                onClick = onCycleCamera,
                                testTag = "hud_camera_button"
                            )
                            HudTopIcon(
                                icon = Icons.Outlined.LightMode,
                                label = "Lampu",
                                active = wheelState.headlightsOn,
                                onClick = onToggleHeadlights,
                                testTag = "hud_lights_button"
                            )
                            HudTopIcon(
                                icon = Icons.Outlined.Refresh,
                                label = "Reset",
                                active = false,
                                onClick = onResetCar,
                                testTag = "hud_reset_button"
                            )
                            HudTopIcon(
                                icon = Icons.Outlined.Apps,
                                label = "Ganti Kontrol",
                                active = false,
                                onClick = {
                                    val entries = ControlScheme.entries
                                    val nextIdx = (entries.indexOf(wheelState.controlScheme) + 1) % entries.size
                                    onSelectControlScheme(entries[nextIdx])
                                },
                                testTag = "hud_cycle_control_button"
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.1f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable { showSettingsSheet = true }
                                    .testTag("hud_wheel_mode_badge")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = "Ganti mode & kalibrasi",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onShiftGear(1) },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("paddle_shift_up")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowUp,
                                    contentDescription = "Gigi Naik",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(
                                text = when (wheelState.virtualGear) {
                                    0 -> "R"
                                    1 -> "N"
                                    else -> (wheelState.virtualGear - 1).toString()
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = if (wheelState.virtualGear == 0) PitAmber else Color.White
                            )
                            IconButton(
                                onClick = { onShiftGear(-1) },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("paddle_shift_down")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Gigi Turun",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }

                    // Bottom Cockpit Controls (Steering Left + (P)/Brake/Gas Right)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(215.dp)
                            .align(Alignment.BottomCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            when (wheelState.controlScheme) {
                                ControlScheme.TOUCH_WHEEL -> {
                                    Touch3SpokeSteeringWheel(
                                        angleDegrees = wheelState.wheelAngleDegrees,
                                        maxHalfLockDegrees = lockDeg / 2f,
                                        onNormalizedSteerChange = onSetManualSteer,
                                        modifier = Modifier
                                            .size(184.dp)
                                            .testTag("touch_steering_wheel")
                                    )
                                }
                                ControlScheme.TOUCH_BUTTONS -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(145.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        SteerArrowButton(
                                            isLeft = true,
                                            isActive = wheelState.normalizedSteer < -0.1f,
                                            onPressedChange = { onSetManualSteer(if (it) -1f else 0f) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .testTag("steer_left_button")
                                        )
                                        SteerArrowButton(
                                            isLeft = false,
                                            isActive = wheelState.normalizedSteer > 0.1f,
                                            onPressedChange = { onSetManualSteer(if (it) 1f else 0f) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .testTag("steer_right_button")
                                        )
                                    }
                                }
                                ControlScheme.ANALOG_SLIDER -> {
                                    AnalogSteerPad(
                                        steer = wheelState.normalizedSteer,
                                        onSteerChange = onSetManualSteer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(145.dp)
                                            .testTag("analog_steer_pad")
                                    )
                                }
                                ControlScheme.GYRO_WHEEL -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Perforated3SpokeWheelCanvas(
                                            angleDegrees = wheelState.wheelAngleDegrees,
                                            modifier = Modifier.size(145.dp)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(
                                                onClick = { onToggleSensor(!wheelState.isSensorActive) },
                                                enabled = wheelState.hasHardwareSensor,
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.testTag("toggle_gyro_sensor_button")
                                            ) {
                                                Icon(
                                                    imageVector = if (wheelState.isSensorActive) Icons.Outlined.Sensors else Icons.Outlined.SensorsOff,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (wheelState.isSensorActive) "On" else "Gyro", style = MaterialTheme.typography.labelSmall)
                                            }
                                            OutlinedButton(
                                                onClick = onRecenter,
                                                enabled = wheelState.isSensorActive,
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.testTag("recenter_gyro_button")
                                            ) {
                                                Icon(Icons.Outlined.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                                ControlScheme.GAMEPAD -> {
                                    Surface(
                                        color = Color.White.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(145.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Outlined.Gamepad, contentDescription = null, tint = TelemetryEmerald, modifier = Modifier.size(18.dp))
                                                Text("GAMEPAD", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = wheelState.connectedGamepads.firstOrNull() ?: "Controller OTG / BT",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color(0xFFCBD5E1)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .pointerInput(Unit) {
                                            detectTapGestures(
                                                onPress = {
                                                    onSetHandbrake(true)
                                                    try {
                                                        tryAwaitRelease()
                                                    } finally {
                                                        onSetHandbrake(false)
                                                    }
                                                }
                                            )
                                        }
                                        .testTag("handbrake_button"),
                                    color = if (wheelState.handbrake) PitAmber.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f),
                                    shape = CircleShape,
                                    border = BorderStroke(2.dp, if (wheelState.handbrake) PitAmber else Color.White.copy(alpha = 0.85f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "(P)",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }

                                PerforatedPedalButton(
                                    isThrottle = false,
                                    isPressed = wheelState.brake > 0.1f,
                                    onPressChange = { onSetBrake(if (it) 1f else 0f) },
                                    modifier = Modifier
                                        .width(102.dp)
                                        .height(68.dp)
                                        .testTag("pedal_brake_pad")
                                )
                            }

                            Spacer(Modifier.width(12.dp))

                            PerforatedPedalButton(
                                isThrottle = true,
                                isPressed = wheelState.throttle > 0.1f,
                                onPressChange = { onSetThrottle(if (it) 1f else 0f) },
                                modifier = Modifier
                                    .width(62.dp)
                                    .height(166.dp)
                                    .testTag("pedal_throttle_pad")
                            )
                        }
                    }
                }
            }

            // Minimal 1-Line Bottom Bar (Mode + UDP Toggle + Settings Button)
            Surface(
                color = CarbonSurface,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showSettingsSheet = true }
                    ) {
                        Text(
                            text = wheelState.controlScheme.displayName,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (wheelState.isBroadcastingUdp) {
                                "UDP Aktif → ${settings.pcHostIp}:${settings.controllerUdpPort}"
                            } else {
                                "Ketuk ikon pengaturan untuk ganti mode & kalibrasi"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (wheelState.isBroadcastingUdp) TelemetryCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = wheelState.isBroadcastingUdp,
                        onCheckedChange = onToggleUdpBroadcast,
                        modifier = Modifier.testTag("toggle_wheel_udp_switch")
                    )
                }
            }
        }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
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
                Text("Ganti Kontrol & Kalibrasi", style = MaterialTheme.typography.headlineMedium)

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ControlScheme.entries.forEach { scheme ->
                        val selected = wheelState.controlScheme == scheme
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectControlScheme(scheme) },
                            label = { Text(scheme.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CorsaRosso.copy(alpha = 0.25f),
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("switch_control_${scheme.name}")
                        )
                    }
                }

                if (wheelState.controlScheme == ControlScheme.GAMEPAD) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = wheelState.connectedGamepads.joinToString().ifBlank { "Gamepad belum terdeteksi" },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = onScanGamepads) { Text("Scan") }
                    }
                }

                HorizontalDivider(color = CarbonBorder.copy(alpha = 0.5f))

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Sudut Putar Setir", style = MaterialTheme.typography.bodyMedium)
                        Text("${lockDeg.roundToInt()}°", style = MaterialTheme.typography.labelLarge, color = PitAmber)
                    }
                    Slider(
                        value = lockDeg,
                        onValueChange = { lockDeg = it },
                        onValueChangeFinished = { onUpdateCalibration(lockDeg, sensitivity, haptic) },
                        valueRange = 180f..900f,
                        colors = SliderDefaults.colors(thumbColor = CorsaRosso, activeTrackColor = CorsaRosso)
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Sensitivitas Gyro", style = MaterialTheme.typography.bodyMedium)
                        Text("${"%.2f".format(sensitivity)}x", style = MaterialTheme.typography.labelLarge, color = TelemetryCyan)
                    }
                    Slider(
                        value = sensitivity,
                        onValueChange = { sensitivity = it },
                        onValueChangeFinished = { onUpdateCalibration(lockDeg, sensitivity, haptic) },
                        valueRange = 0.5f..3.0f,
                        colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Getaran Haptic", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = haptic,
                        onCheckedChange = {
                            haptic = it
                            onUpdateCalibration(lockDeg, sensitivity, it)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.WifiTethering, contentDescription = null, tint = TelemetryCyan)
                        Text("Stream Input UDP (${settings.pcHostIp}:${settings.controllerUdpPort})", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = wheelState.isBroadcastingUdp, onCheckedChange = onToggleUdpBroadcast)
                }
            }
        }
    }
}

@Composable
private fun HudTopIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = if (active) TelemetryCyan.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .size(40.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) TelemetryCyan else Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun Touch3SpokeSteeringWheel(
    angleDegrees: Float,
    maxHalfLockDegrees: Float,
    onNormalizedSteerChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var wheelSize by remember { mutableStateOf(IntSize.Zero) }
    var lastTouchAngle by remember { mutableFloatStateOf(0f) }
    var accumulatedDegrees by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .onSizeChanged { wheelSize = it }
            .pointerInput(maxHalfLockDegrees) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val cx = wheelSize.width / 2f
                        val cy = wheelSize.height / 2f
                        lastTouchAngle = Math.toDegrees(atan2((offset.y - cy).toDouble(), (offset.x - cx).toDouble())).toFloat()
                    },
                    onDragEnd = {
                        accumulatedDegrees = 0f
                        onNormalizedSteerChange(0f)
                    },
                    onDragCancel = {
                        accumulatedDegrees = 0f
                        onNormalizedSteerChange(0f)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val cx = wheelSize.width / 2f
                        val cy = wheelSize.height / 2f
                        val currentAngle = Math.toDegrees(
                            atan2((change.position.y - cy).toDouble(), (change.position.x - cx).toDouble())
                        ).toFloat()

                        var delta = currentAngle - lastTouchAngle
                        if (delta > 180f) delta -= 360f
                        if (delta < -180f) delta += 360f
                        lastTouchAngle = currentAngle

                        accumulatedDegrees = (accumulatedDegrees + delta)
                            .coerceIn(-maxHalfLockDegrees, maxHalfLockDegrees)
                        val normalized = (accumulatedDegrees / maxHalfLockDegrees).coerceIn(-1f, 1f)
                        onNormalizedSteerChange(normalized)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Perforated3SpokeWheelCanvas(
            angleDegrees = angleDegrees,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun Perforated3SpokeWheelCanvas(
    angleDegrees: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f - 10.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        val rimColor = Color(0xFFE2E8F0).copy(alpha = 0.92f)
        val holeColor = Color(0xFF10151F)

        rotate(degrees = angleDegrees, pivot = center) {
            drawCircle(
                color = rimColor,
                radius = radius,
                center = center,
                style = Stroke(width = 14.dp.toPx())
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.25f),
                radius = radius - 7.dp.toPx(),
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            val spokeAnglesDeg = listOf(188f, -8f, 90f)
            spokeAnglesDeg.forEach { deg ->
                val rad = Math.toRadians(deg.toDouble())
                val endX = center.x + (radius - 6.dp.toPx()) * cos(rad).toFloat()
                val endY = center.y + (radius - 6.dp.toPx()) * sin(rad).toFloat()
                drawLine(
                    color = rimColor,
                    start = center,
                    end = Offset(endX, endY),
                    strokeWidth = 14.dp.toPx(),
                    cap = StrokeCap.Round
                )
                listOf(0.45f, 0.7f).forEach { t ->
                    val hx = center.x + (radius - 6.dp.toPx()) * t * cos(rad).toFloat()
                    val hy = center.y + (radius - 6.dp.toPx()) * t * sin(rad).toFloat()
                    drawCircle(
                        color = holeColor,
                        radius = 3.2.dp.toPx(),
                        center = Offset(hx, hy)
                    )
                }
            }

            drawCircle(color = rimColor, radius = 18.dp.toPx(), center = center)
            drawCircle(color = holeColor, radius = 7.dp.toPx(), center = center)
            drawCircle(color = CorsaRosso, radius = 3.dp.toPx(), center = Offset(center.x, center.y - radius))
        }
    }
}

@Composable
private fun PerforatedPedalButton(
    isThrottle: Boolean,
    isPressed: Boolean,
    onPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val baseColor = when {
        isPressed && isThrottle -> TelemetryEmerald.copy(alpha = 0.92f)
        isPressed && !isThrottle -> CorsaRosso.copy(alpha = 0.92f)
        else -> Color(0xFFE2E8F0).copy(alpha = 0.88f)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .pointerInput(isThrottle) {
                detectTapGestures(
                    onPress = {
                        onPressChange(true)
                        try {
                            tryAwaitRelease()
                        } finally {
                            onPressChange(false)
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(
                color = baseColor,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF475569),
                topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                style = Stroke(width = 2.dp.toPx())
            )

            val cols = if (isThrottle) 2 else 4
            val rows = if (isThrottle) 5 else 3
            val padX = size.width * 0.24f
            val padY = size.height * 0.18f
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
            val dotRadius = if (isThrottle) 4.2.dp.toPx() else 3.8.dp.toPx()

            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val x = if (cols == 1) size.width / 2f else padX + usableW * (c.toFloat() / (cols - 1))
                    val y = if (rows == 1) size.height / 2f else padY + usableH * (r.toFloat() / (rows - 1))
                    drawCircle(
                        color = Color(0xFF1E293B),
                        radius = dotRadius,
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}

@Composable
private fun SteerArrowButton(
    isLeft: Boolean,
    isActive: Boolean,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .pointerInput(isLeft) {
                detectTapGestures(
                    onPress = {
                        onPressedChange(true)
                        try {
                            tryAwaitRelease()
                        } finally {
                            onPressedChange(false)
                        }
                    }
                )
            },
        color = if (isActive) TelemetryCyan.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.1f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, if (isActive) TelemetryCyan else Color.White.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isLeft) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = if (isLeft) "Belok Kiri" else "Belok Kanan",
                tint = if (isActive) TelemetryCyan else Color.White,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = if (isLeft) "KIRI" else "KANAN",
                style = MaterialTheme.typography.labelLarge,
                color = if (isActive) TelemetryCyan else Color.White
            )
        }
    }
}

@Composable
private fun AnalogSteerPad(
    steer: Float,
    onSteerChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var widthPx by remember { mutableFloatStateOf(1f) }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = { onSteerChange(0f) },
                    onDragCancel = { onSteerChange(0f) },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val normalized = ((change.position.x / widthPx) * 2f - 1f).coerceIn(-1f, 1f)
                        onSteerChange(normalized)
                    }
                )
            },
        color = Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, TelemetryCyan.copy(alpha = 0.6f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Text(
                text = "ANALOG SETIR (GESER)",
                style = MaterialTheme.typography.labelSmall,
                color = TelemetryCyan,
                modifier = Modifier.align(Alignment.TopCenter)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .align(Alignment.Center)
                    .background(CarbonElevated, RoundedCornerShape(5.dp))
            )
            val bias = (steer + 1f) / 2f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (bias > 0.01f) Spacer(Modifier.weight(bias.coerceIn(0.01f, 0.98f)))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(TelemetryCyan, CircleShape)
                )
                val rightWeight = 1f - bias
                if (rightWeight > 0.01f) Spacer(Modifier.weight(rightWeight.coerceIn(0.01f, 0.98f)))
            }
        }
    }
}
