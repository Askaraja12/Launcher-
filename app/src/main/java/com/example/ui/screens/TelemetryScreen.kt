package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bridge.AcTelemetryFrame
import com.example.bridge.TelemetryConnectionState
import com.example.data.local.BridgeSettings
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.CorsaRosso
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PitAmber
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TelemetryEmerald
import kotlin.math.roundToInt

@Composable
fun TelemetryScreen(
    telemetryState: TelemetryConnectionState,
    settings: BridgeSettings,
    onConnect: (ip: String, port: Int) -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    var ipInput by remember(settings.pcHostIp) { mutableStateOf(settings.pcHostIp) }
    var portInput by remember(settings.telemetryPort) { mutableStateOf(settings.telemetryPort.toString()) }

    val frame = (telemetryState as? TelemetryConnectionState.Live)?.frame ?: AcTelemetryFrame()
    val isConnectedOrListening = telemetryState !is TelemetryConnectionState.Disconnected &&
        telemetryState !is TelemetryConnectionState.Error

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. UDP Connection Bar
            item {
                Surface(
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
                            Text(
                                text = "PIT-WALL TELEMETRI UDP",
                                style = MaterialTheme.typography.titleLarge
                            )
                            TelemetryStatusBadge(telemetryState)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = ipInput,
                                onValueChange = { ipInput = it },
                                label = { Text("IP AC (PC atau 127.0.0.1)") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.7f)
                                    .testTag("telemetry_ip_input")
                            )
                            OutlinedTextField(
                                value = portInput,
                                onValueChange = { portInput = it.filter(Char::isDigit) },
                                label = { Text("Port UDP") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(0.9f)
                                    .testTag("telemetry_port_input")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isConnectedOrListening) {
                                OutlinedButton(
                                    onClick = onDisconnect,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("telemetry_disconnect_button")
                                ) {
                                    Icon(Icons.Outlined.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Putuskan UDP")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        onConnect(ipInput, portInput.toIntOrNull() ?: 9996)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CorsaRosso),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("telemetry_connect_button")
                                ) {
                                    Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Hubungkan UDP :${portInput.ifEmpty { "9996" }}")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    ipInput = "127.0.0.1"
                                    onConnect("127.0.0.1", portInput.toIntOrNull() ?: 9996)
                                },
                                modifier = Modifier.testTag("telemetry_localhost_button")
                            ) {
                                Text("Lokal Winlator")
                            }
                        }

                        val helperText = when (telemetryState) {
                            is TelemetryConnectionState.Disconnected ->
                                "Menunggu koneksi. Pastikan Assetto Corsa sedang berada di lintasan (port default 9996)."
                            is TelemetryConnectionState.Listening ->
                                "Handshake dikirim (${telemetryState.packetsSent}x) ke ${telemetryState.host}:${telemetryState.port}. Menunggu paket RTCarInfo dari AC..."
                            is TelemetryConnectionState.Live ->
                                "Menerima data real-time dari ${telemetryState.host}:${telemetryState.port} (${telemetryState.frame.packetsReceived} paket)"
                            is TelemetryConnectionState.Error ->
                                "Error soket UDP: ${telemetryState.message}"
                        }
                        Text(
                            text = helperText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (telemetryState is TelemetryConnectionState.Error) Color(0xFFFCA5A5) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 2. Shift-Light RPM & Speed / Gear Cluster
            item {
                Surface(
                    color = CarbonSurface,
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        RpmShiftLightBar(rpm = frame.engineRpm, maxRpm = 9000f)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${frame.speedKmh.roundToInt()}",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "KM/H",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TelemetryCyan
                                )
                            }

                            Surface(
                                color = CarbonVoid,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.5.dp, CorsaRosso.copy(alpha = 0.7f)),
                                modifier = Modifier.size(92.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = frame.gearLabel,
                                            style = MaterialTheme.typography.displayLarge,
                                            color = if (frame.gear == 0) PitAmber else CorsaRosso
                                        )
                                        Text(
                                            text = "GEAR",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${frame.engineRpm.roundToInt()}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = Color.White
                                )
                                Text(
                                    text = "RPM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PitAmber
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AssistFlagPill("ABS", frame.absActive, PitAmber)
                                    AssistFlagPill("TC", frame.tcActive, TelemetryCyan)
                                    AssistFlagPill("PIT", frame.inPit, TelemetryEmerald)
                                }
                            }
                        }

                        // Pedal Telemetry Bars
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PedalTelemetryRow("GAS", frame.gas, TelemetryEmerald)
                            PedalTelemetryRow("REM", frame.brake, CorsaRosso)
                            PedalTelemetryRow("KOPLING", frame.clutch, PitAmber)
                        }
                    }
                }
            }

            // 3. Lap Timing & G-Force Meter
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = CarbonSurface,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("WAKTU LAP", style = MaterialTheme.typography.labelLarge, color = TelemetryCyan)
                            LapRow("Lap Saat Ini", formatLapMs(frame.lapTimeMs))
                            LapRow("Lap Terakhir", formatLapMs(frame.lastLapMs))
                            LapRow("Lap Terbaik", formatLapMs(frame.bestLapMs), highlight = true)
                            LapRow("Total Lap", frame.lapCount.toString())
                        }
                    }

                    Surface(
                        color = CarbonSurface,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("G-FORCE", style = MaterialTheme.typography.labelLarge, color = PitAmber)
                            GForceMeterCanvas(
                                lateralG = frame.gForceLateral,
                                longitudinalG = frame.gForceLongitudinal,
                                modifier = Modifier.size(110.dp)
                            )
                            Text(
                                text = "Lat ${"%.2f".format(frame.gForceLateral)}g • Lon ${"%.2f".format(frame.gForceLongitudinal)}g",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryStatusBadge(state: TelemetryConnectionState) {
    val (label, dotColor) = when (state) {
        is TelemetryConnectionState.Disconnected -> "OFFLINE" to Color(0xFF64748B)
        is TelemetryConnectionState.Listening -> "MENUNGGU AC" to PitAmber
        is TelemetryConnectionState.Live -> "LIVE UDP" to TelemetryEmerald
        is TelemetryConnectionState.Error -> "ERROR" to CorsaRosso
    }
    Surface(
        color = CarbonElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(dotColor, CircleShape)
            )
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}

@Composable
private fun RpmShiftLightBar(rpm: Float, maxRpm: Float) {
    val fraction = (rpm / maxRpm).coerceIn(0f, 1f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(18.dp)
    ) {
        val segments = 14
        val gap = 6.dp.toPx()
        val segWidth = (size.width - gap * (segments - 1)) / segments
        val litCount = (fraction * segments).roundToInt()

        for (i in 0 until segments) {
            val activeColor = when {
                i < 5 -> TelemetryEmerald
                i < 10 -> PitAmber
                else -> CorsaRosso
            }
            val color = if (i < litCount) activeColor else CarbonElevated
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (segWidth + gap), 0f),
                size = Size(segWidth, size.height),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }
    }
}

@Composable
private fun PedalTelemetryRow(label: String, value: Float, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(64.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LinearProgressIndicator(
            progress = { value.coerceIn(0f, 1f) },
            color = color,
            trackColor = CarbonVoid,
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
        )
        Text(
            text = "${(value * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(40.dp),
            color = Color.White
        )
    }
}

@Composable
private fun AssistFlagPill(label: String, active: Boolean, color: Color) {
    Surface(
        color = if (active) color.copy(alpha = 0.25f) else CarbonElevated,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, if (active) color else CarbonBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) color else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun LapRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = if (highlight) TelemetryEmerald else Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun GForceMeterCanvas(
    lateralG: Float,
    longitudinalG: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f - 4.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            color = CarbonVoid,
            radius = radius,
            center = center
        )
        drawCircle(
            color = CarbonBorder,
            radius = radius,
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawCircle(
            color = CarbonBorder.copy(alpha = 0.5f),
            radius = radius * 0.5f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
        drawLine(
            color = CarbonBorder.copy(alpha = 0.5f),
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = CarbonBorder.copy(alpha = 0.5f),
            start = Offset(center.x, center.y - radius),
            end = Offset(center.x, center.y + radius),
            strokeWidth = 1.dp.toPx()
        )

        val maxG = 2.5f
        val dotX = center.x + (lateralG / maxG).coerceIn(-1f, 1f) * radius * 0.85f
        val dotY = center.y + (longitudinalG / maxG).coerceIn(-1f, 1f) * radius * 0.85f
        drawCircle(
            color = CorsaRosso,
            radius = 6.dp.toPx(),
            center = Offset(dotX, dotY)
        )
    }
}

private fun formatLapMs(ms: Int): String {
    if (ms <= 0) return "--:--.---"
    val minutes = ms / 60000
    val seconds = (ms % 60000) / 1000
    val millis = ms % 1000
    return "%02d:%02d.%03d".format(minutes, seconds, millis)
}
