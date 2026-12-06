package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ControlScheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "ac_bridge_settings")

data class BridgeSettings(
    val pcHostIp: String = "192.168.1.100",
    val pcMacAddress: String = "",
    val telemetryPort: Int = 9996,
    val controllerUdpPort: Int = 9997,
    val wheelLockDegrees: Float = 360f,
    val gyroSensitivity: Float = 1.25f,
    val hapticFeedback: Boolean = true,
    val acFolderUri: String = "",
    val acFolderLabel: String = "",
    val activeControlScheme: String = ControlScheme.TOUCH_WHEEL.name
) {
    fun controlSchemeEnum(): ControlScheme =
        ControlScheme.entries.firstOrNull { it.name == activeControlScheme } ?: ControlScheme.TOUCH_WHEEL
}

class BridgeSettingsDataStore(private val context: Context) {
    private object Keys {
        val PC_HOST_IP = stringPreferencesKey("pc_host_ip")
        val PC_MAC_ADDRESS = stringPreferencesKey("pc_mac_address")
        val TELEMETRY_PORT = intPreferencesKey("telemetry_port")
        val CONTROLLER_UDP_PORT = intPreferencesKey("controller_udp_port")
        val WHEEL_LOCK_DEGREES = floatPreferencesKey("wheel_lock_degrees")
        val GYRO_SENSITIVITY = floatPreferencesKey("gyro_sensitivity")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val AC_FOLDER_URI = stringPreferencesKey("ac_folder_uri")
        val AC_FOLDER_LABEL = stringPreferencesKey("ac_folder_label")
        val ACTIVE_CONTROL_SCHEME = stringPreferencesKey("active_control_scheme")
    }

    val settingsFlow: Flow<BridgeSettings> = context.dataStore.data.map { prefs ->
        BridgeSettings(
            pcHostIp = prefs[Keys.PC_HOST_IP] ?: "192.168.1.100",
            pcMacAddress = prefs[Keys.PC_MAC_ADDRESS] ?: "",
            telemetryPort = prefs[Keys.TELEMETRY_PORT] ?: 9996,
            controllerUdpPort = prefs[Keys.CONTROLLER_UDP_PORT] ?: 9997,
            wheelLockDegrees = prefs[Keys.WHEEL_LOCK_DEGREES] ?: 360f,
            gyroSensitivity = prefs[Keys.GYRO_SENSITIVITY] ?: 1.25f,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            acFolderUri = prefs[Keys.AC_FOLDER_URI] ?: "",
            acFolderLabel = prefs[Keys.AC_FOLDER_LABEL] ?: "",
            activeControlScheme = prefs[Keys.ACTIVE_CONTROL_SCHEME] ?: ControlScheme.TOUCH_WHEEL.name
        )
    }

    suspend fun updateHostConfig(ip: String, mac: String, telemetryPort: Int, controllerPort: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PC_HOST_IP] = ip.trim()
            prefs[Keys.PC_MAC_ADDRESS] = mac.trim().uppercase()
            prefs[Keys.TELEMETRY_PORT] = telemetryPort
            prefs[Keys.CONTROLLER_UDP_PORT] = controllerPort
        }
    }

    suspend fun updateWheelConfig(lockDegrees: Float, sensitivity: Float, haptic: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WHEEL_LOCK_DEGREES] = lockDegrees
            prefs[Keys.GYRO_SENSITIVITY] = sensitivity
            prefs[Keys.HAPTIC_FEEDBACK] = haptic
        }
    }

    suspend fun updateAcFolder(uri: String, label: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AC_FOLDER_URI] = uri
            prefs[Keys.AC_FOLDER_LABEL] = label
        }
    }

    suspend fun updateControlScheme(scheme: ControlScheme) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_CONTROL_SCHEME] = scheme.name
        }
    }
}
