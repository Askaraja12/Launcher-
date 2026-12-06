package com.example.bridge

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class AcTelemetryFrame(
    val speedKmh: Float = 0f,
    val engineRpm: Float = 0f,
    val gear: Int = 1, // AC protocol: 0=R, 1=N, 2=1st, 3=2nd...
    val gas: Float = 0f,
    val brake: Float = 0f,
    val clutch: Float = 0f,
    val steerDegrees: Float = 0f,
    val gForceLateral: Float = 0f,
    val gForceLongitudinal: Float = 0f,
    val lapTimeMs: Int = 0,
    val lastLapMs: Int = 0,
    val bestLapMs: Int = 0,
    val lapCount: Int = 0,
    val absActive: Boolean = false,
    val tcActive: Boolean = false,
    val inPit: Boolean = false,
    val packetsReceived: Long = 0L
) {
    val gearLabel: String
        get() = when (gear) {
            0 -> "R"
            1 -> "N"
            else -> (gear - 1).toString()
        }
}

sealed interface TelemetryConnectionState {
    data object Disconnected : TelemetryConnectionState
    data class Listening(val host: String, val port: Int, val packetsSent: Int) : TelemetryConnectionState
    data class Live(val host: String, val port: Int, val frame: AcTelemetryFrame) : TelemetryConnectionState
    data class Error(val message: String) : TelemetryConnectionState
}

/**
 * Implements the official Assetto Corsa UDP Telemetry Protocol (default port 9996).
 * Sends Handshaker packets (op=0 handshake, op=1 subscribe RTCarInfo, op=3 dismiss)
 * and decodes little-endian RTCarInfo binary frames.
 */
class AcTelemetryClient(private val scope: CoroutineScope) {
    private val _state = MutableStateFlow<TelemetryConnectionState>(TelemetryConnectionState.Disconnected)
    val state: StateFlow<TelemetryConnectionState> = _state.asStateFlow()

    private var job: Job? = null
    private var activeSocket: DatagramSocket? = null
    private var activeAddress: InetAddress? = null
    private var activePort: Int = 9996

    fun connect(hostIp: String, port: Int = 9996) {
        disconnect()
        val cleanHost = hostIp.trim().ifEmpty { "127.0.0.1" }
        activePort = port

        job = scope.launch(Dispatchers.IO) {
            var socket: DatagramSocket? = null
            try {
                val addr = InetAddress.getByName(cleanHost)
                activeAddress = addr
                socket = DatagramSocket()
                socket.soTimeout = 1200
                activeSocket = socket

                // 1. Handshake (operationId = 0)
                sendHandshaker(socket, addr, port, operationId = 0)
                _state.value = TelemetryConnectionState.Listening(cleanHost, port, 1)

                // Wait briefly for handshake ack packet (328 bytes or >= 4 bytes)
                val rxBuffer = ByteArray(512)
                var handshakeAcked = false
                var packetCount = 0L

                while (isActive) {
                    if (!handshakeAcked) {
                        sendHandshaker(socket, addr, port, operationId = 1)
                        handshakeAcked = true
                    }

                    val rxPacket = DatagramPacket(rxBuffer, rxBuffer.size)
                    try {
                        socket.receive(rxPacket)
                        val len = rxPacket.length
                        if (len >= 80) {
                            packetCount++
                            val frame = decodeRtCarInfo(rxBuffer, len, packetCount)
                            _state.value = TelemetryConnectionState.Live(cleanHost, port, frame)
                        }
                    } catch (_: SocketTimeoutException) {
                        // Re-send subscribe handshake periodically while waiting for AC session
                        sendHandshaker(socket, addr, port, operationId = 0)
                        sendHandshaker(socket, addr, port, operationId = 1)
                        val current = _state.value
                        if (current is TelemetryConnectionState.Listening) {
                            _state.value = current.copy(packetsSent = current.packetsSent + 1)
                        } else if (current !is TelemetryConnectionState.Live) {
                            _state.value = TelemetryConnectionState.Listening(cleanHost, port, 1)
                        }
                    }
                }
            } catch (e: Exception) {
                if (isActive) {
                    _state.value = TelemetryConnectionState.Error(
                        e.localizedMessage ?: "Gagal membuka soket UDP $cleanHost:$port"
                    )
                }
            } finally {
                runCatching {
                    val s = socket
                    val a = activeAddress
                    if (s != null && a != null && !s.isClosed) {
                        sendHandshaker(s, a, port, operationId = 3)
                    }
                }
                runCatching { socket?.close() }
                activeSocket = null
            }
        }
    }

    fun disconnect() {
        job?.cancel()
        job = null
        runCatching { activeSocket?.close() }
        activeSocket = null
        _state.value = TelemetryConnectionState.Disconnected
    }

    private fun sendHandshaker(
        socket: DatagramSocket,
        address: InetAddress,
        port: Int,
        operationId: Int
    ) {
        val buf = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(1) // identifier: Android/Mobile
        buf.putInt(1) // version
        buf.putInt(operationId) // 0=HANDSHAKE, 1=SUBSCRIBE_UPDATE, 3=DISMISS
        val bytes = buf.array()
        socket.send(DatagramPacket(bytes, bytes.size, address, port))
    }

    private fun decodeRtCarInfo(data: ByteArray, length: Int, count: Long): AcTelemetryFrame {
        val bb = ByteBuffer.wrap(data, 0, length).order(ByteOrder.LITTLE_ENDIAN)
        // Header: char identifier[4], int size
        bb.position(8)
        val speedKmh = bb.float
        bb.float // speed_Mph
        bb.float // speed_Ms
        val isAbsEnabled = bb.get() != 0.toByte()
        val isAbsInAction = bb.get() != 0.toByte()
        val isTcInAction = bb.get() != 0.toByte()
        val isTcEnabled = bb.get() != 0.toByte()
        val isInPit = bb.get() != 0.toByte()
        bb.get() // isEngineLimiterOn
        // 2 bytes struct alignment padding to reach offset 28
        bb.position(28)
        bb.float // accG_vertical
        val accGHoriz = bb.float
        val accGFront = bb.float
        val lapTime = bb.int
        val lastLap = bb.int
        val bestLap = bb.int
        val lapCount = bb.int
        val gas = bb.float
        val brake = bb.float
        val clutch = bb.float
        val engineRpm = bb.float
        val steer = bb.float
        val gear = bb.int

        return AcTelemetryFrame(
            speedKmh = speedKmh.coerceIn(0f, 500f),
            engineRpm = engineRpm.coerceIn(0f, 20000f),
            gear = gear,
            gas = gas.coerceIn(0f, 1f),
            brake = brake.coerceIn(0f, 1f),
            clutch = clutch.coerceIn(0f, 1f),
            steerDegrees = steer,
            gForceLateral = accGHoriz,
            gForceLongitudinal = accGFront,
            lapTimeMs = lapTime.coerceAtLeast(0),
            lastLapMs = lastLap.coerceAtLeast(0),
            bestLapMs = bestLap.coerceAtLeast(0),
            lapCount = lapCount.coerceAtLeast(0),
            absActive = isAbsEnabled && isAbsInAction,
            tcActive = isTcEnabled && isTcInAction,
            inPit = isInPit,
            packetsReceived = count
        )
    }
}
