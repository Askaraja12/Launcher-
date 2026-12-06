package com.example.bridge

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.InputDevice
import com.example.data.model.ControlScheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import kotlin.math.atan2
import kotlin.math.roundToInt

data class GyroWheelState(
    val controlScheme: ControlScheme = ControlScheme.TOUCH_WHEEL,
    val hasHardwareSensor: Boolean = false,
    val sensorName: String = "Tidak terdeteksi",
    val isSensorActive: Boolean = false,
    val connectedGamepads: List<String> = emptyList(),
    val rawTiltDegrees: Float = 0f,
    val calibratedZeroDegrees: Float = 0f,
    val normalizedSteer: Float = 0f, // -1.0 (Left) .. +1.0 (Right)
    val wheelAngleDegrees: Float = 0f,
    val throttle: Float = 0f,
    val brake: Float = 0f,
    val handbrake: Boolean = false,
    val headlightsOn: Boolean = false,
    val cameraIndex: Int = 0,
    val virtualGear: Int = 2, // Default 1st gear for cockpit look
    val isBroadcastingUdp: Boolean = false,
    val packetsSent: Long = 0L,
    val lastUdpError: String? = null
)

/**
 * Unified Android racing controller bridge supporting:
 * - Classic racing Touch Left/Right steer buttons + Gas/Brake/Handbrake hold buttons
 * - Analog horizontal thumb steering slider
 * - Hardware Gyroscope/Orientation tilt wheel via SensorManager
 * - Connected USB/Bluetooth Gamepad detection via InputDevice
 * Streams 60Hz JSON controller frames over UDP to PC / local Winlator-Termux helper.
 */
class GyroWheelController(
    context: Context,
    private val scope: CoroutineScope
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val activeSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val _state = MutableStateFlow(
        GyroWheelState(
            hasHardwareSensor = activeSensor != null,
            sensorName = activeSensor?.name ?: "Sensor orientasi tidak tersedia",
            connectedGamepads = scanPhysicalGamepads()
        )
    )
    val state: StateFlow<GyroWheelState> = _state.asStateFlow()

    private var wheelLockDegrees: Float = 360f
    private var sensitivity: Float = 1.25f
    private var hapticEnabled: Boolean = true
    private var udpJob: Job? = null

    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

    fun scanGamepads() {
        _state.value = _state.value.copy(connectedGamepads = scanPhysicalGamepads())
    }

    private fun scanPhysicalGamepads(): List<String> {
        return InputDevice.getDeviceIds().toList().mapNotNull { id ->
            val dev = InputDevice.getDevice(id) ?: return@mapNotNull null
            val sources = dev.sources
            val isGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            if (isGamepad && !dev.isVirtual) dev.name else null
        }.distinct()
    }

    fun setControlScheme(scheme: ControlScheme) {
        if (scheme == ControlScheme.GYRO_WHEEL) {
            startSensor()
        } else {
            stopSensor()
        }
        _state.value = _state.value.copy(
            controlScheme = scheme,
            normalizedSteer = 0f,
            wheelAngleDegrees = 0f
        )
        scanGamepads()
        triggerTickHaptic()
    }

    fun updateCalibration(lockDegrees: Float, sens: Float, haptic: Boolean) {
        wheelLockDegrees = lockDegrees.coerceIn(180f, 900f)
        sensitivity = sens.coerceIn(0.5f, 3.0f)
        hapticEnabled = haptic
    }

    fun startSensor() {
        val sensor = activeSensor ?: return
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        _state.value = _state.value.copy(isSensorActive = true)
    }

    fun stopSensor() {
        sensorManager.unregisterListener(this)
        _state.value = _state.value.copy(isSensorActive = false)
    }

    fun recenterZero() {
        val currentRaw = _state.value.rawTiltDegrees
        _state.value = _state.value.copy(
            calibratedZeroDegrees = currentRaw,
            normalizedSteer = 0f,
            wheelAngleDegrees = 0f
        )
        triggerTickHaptic()
    }

    fun setManualSteer(normalized: Float) {
        val clamped = normalized.coerceIn(-1f, 1f)
        _state.value = _state.value.copy(
            normalizedSteer = clamped,
            wheelAngleDegrees = clamped * (wheelLockDegrees / 2f)
        )
    }

    fun setThrottle(value: Float) {
        _state.value = _state.value.copy(throttle = value.coerceIn(0f, 1f))
    }

    fun setBrake(value: Float) {
        _state.value = _state.value.copy(brake = value.coerceIn(0f, 1f))
    }

    fun setHandbrake(active: Boolean) {
        _state.value = _state.value.copy(handbrake = active)
        if (active) triggerTickHaptic()
    }

    fun setPedals(throttle: Float, brake: Float) {
        _state.value = _state.value.copy(
            throttle = throttle.coerceIn(0f, 1f),
            brake = brake.coerceIn(0f, 1f)
        )
    }

    fun shiftGear(delta: Int) {
        val next = (_state.value.virtualGear + delta).coerceIn(0, 7)
        _state.value = _state.value.copy(virtualGear = next)
        triggerTickHaptic()
    }

    fun toggleHeadlights() {
        _state.value = _state.value.copy(headlightsOn = !_state.value.headlightsOn)
        triggerTickHaptic()
    }

    fun cycleCamera() {
        _state.value = _state.value.copy(cameraIndex = (_state.value.cameraIndex + 1) % 5)
        triggerTickHaptic()
    }

    fun triggerCarReset() {
        _state.value = _state.value.copy(
            normalizedSteer = 0f,
            wheelAngleDegrees = 0f,
            throttle = 0f,
            brake = 0f,
            handbrake = false
        )
        triggerTickHaptic()
    }

    fun startUdpBroadcast(targetIp: String, port: Int) {
        stopUdpBroadcast()
        val cleanIp = targetIp.trim().ifEmpty { "127.0.0.1" }
        udpJob = scope.launch(Dispatchers.IO) {
            _state.value = _state.value.copy(isBroadcastingUdp = true, lastUdpError = null)
            try {
                val address = InetAddress.getByName(cleanIp)
                DatagramSocket().use { socket ->
                    while (isActive) {
                        val s = _state.value
                        val payload = JSONObject().apply {
                            put("type", "ac_android_input")
                            put("mode", s.controlScheme.name)
                            put("steer", ((s.normalizedSteer * 1000f).roundToInt() / 1000f).toDouble())
                            put("throttle", ((s.throttle * 1000f).roundToInt() / 1000f).toDouble())
                            put("brake", ((s.brake * 1000f).roundToInt() / 1000f).toDouble())
                            put("handbrake", if (s.handbrake) 1 else 0)
                            put("headlights", if (s.headlightsOn) 1 else 0)
                            put("camera", s.cameraIndex)
                            put("gear", s.virtualGear)
                        }.toString().toByteArray(Charsets.UTF_8)

                        socket.send(DatagramPacket(payload, payload.size, address, port))
                        _state.value = _state.value.copy(packetsSent = _state.value.packetsSent + 1)
                        delay(16L) // ~60Hz input stream
                    }
                }
            } catch (e: Exception) {
                if (isActive) {
                    _state.value = _state.value.copy(
                        isBroadcastingUdp = false,
                        lastUdpError = e.localizedMessage ?: "Gagal streaming UDP"
                    )
                }
            }
        }
    }

    fun stopUdpBroadcast() {
        udpJob?.cancel()
        udpJob = null
        _state.value = _state.value.copy(isBroadcastingUdp = false)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (_state.value.controlScheme != ControlScheme.GYRO_WHEEL) return

        val rawDeg = when (event.sensor.type) {
            Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                Math.toDegrees(orientationAngles[2].toDouble()).toFloat()
            }
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                Math.toDegrees(atan2(-x.toDouble(), y.toDouble())).toFloat()
            }
            else -> 0f
        }

        val delta = rawDeg - _state.value.calibratedZeroDegrees
        val maxTiltForFullLock = 45f / sensitivity
        val normalized = (delta / maxTiltForFullLock).coerceIn(-1f, 1f)
        val visualAngle = normalized * (wheelLockDegrees / 2f)

        _state.value = _state.value.copy(
            rawTiltDegrees = rawDeg,
            normalizedSteer = normalized,
            wheelAngleDegrees = visualAngle
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun triggerTickHaptic() {
        if (!hapticEnabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(25L)
        }
    }
}
