package com.example.data.repository

import com.example.data.local.BridgeSettings
import com.example.data.local.BridgeSettingsDataStore
import com.example.data.local.LaunchProfileDao
import com.example.data.model.ControlScheme
import com.example.data.model.GraphicsPreset
import com.example.data.model.LaunchMode
import com.example.data.model.LaunchProfileEntity
import com.example.data.model.TargetBridgeApp
import kotlinx.coroutines.flow.Flow

class LauncherRepository(
    private val dao: LaunchProfileDao,
    private val settingsStore: BridgeSettingsDataStore
) {
    val profiles: Flow<List<LaunchProfileEntity>> = dao.observeAllProfiles()
    val settings: Flow<BridgeSettings> = settingsStore.settingsFlow

    suspend fun ensureDefaultProfiles() {
        if (dao.getCount() == 0) {
            dao.insertAll(defaultProfiles())
        }
    }

    suspend fun upsertProfile(profile: LaunchProfileEntity): Long = dao.upsertProfile(profile)

    suspend fun deleteProfile(id: Long) = dao.deleteById(id)

    suspend fun markLaunched(id: Long) = dao.markLaunched(id, System.currentTimeMillis())

    suspend fun togglePin(id: Long, pinned: Boolean) = dao.setPinned(id, pinned)

    suspend fun updateHostConfig(ip: String, mac: String, telemetryPort: Int, controllerPort: Int) {
        settingsStore.updateHostConfig(ip, mac, telemetryPort, controllerPort)
    }

    suspend fun updateWheelConfig(lockDegrees: Float, sensitivity: Float, haptic: Boolean) {
        settingsStore.updateWheelConfig(lockDegrees, sensitivity, haptic)
    }

    suspend fun updateAcFolder(uri: String, label: String) {
        settingsStore.updateAcFolder(uri, label)
    }

    suspend fun updateControlScheme(scheme: com.example.data.model.ControlScheme) {
        settingsStore.updateControlScheme(scheme)
    }

    private fun defaultProfiles(): List<LaunchProfileEntity> = listOf(
        LaunchProfileEntity(
            name = "Monza GT3 Sprint",
            carName = "Porsche 911 GT3 R (2016)",
            carId = "ks_porsche_911_gt3_r_2016",
            trackName = "Autodromo Nazionale Monza",
            trackId = "monza",
            launchMode = LaunchMode.PC_STREAMING.name,
            targetApp = TargetBridgeApp.MOONLIGHT.name,
            graphicsPreset = GraphicsPreset.ULTRA_STREAM.name,
            controlScheme = ControlScheme.GAMEPAD.name,
            hostIp = "192.168.1.100",
            winlatorResolution = "1920x1080",
            dxvkHud = false,
            box64DynarecLevel = 2,
            fpsLock = 60,
            shadowQuality = 2048,
            aaSamples = 4,
            reflectionFaces = 6,
            smokeEnabled = true,
            postProcessEnabled = true,
            isPinned = true
        ),
        LaunchProfileEntity(
            name = "Winlator 60FPS Drift",
            carName = "Mazda RX-7 Tuned",
            carId = "ks_mazda_rx7_tuned",
            trackName = "Drift Playground",
            trackId = "drift",
            launchMode = LaunchMode.WINLATOR_CONTAINER.name,
            targetApp = TargetBridgeApp.WINLATOR.name,
            graphicsPreset = GraphicsPreset.WINLATOR_720P.name,
            controlScheme = ControlScheme.TOUCH_BUTTONS.name,
            hostIp = "127.0.0.1",
            winlatorResolution = "1280x720",
            dxvkHud = true,
            box64DynarecLevel = 3,
            fpsLock = 60,
            shadowQuality = 512,
            aaSamples = 1,
            reflectionFaces = 1,
            smokeEnabled = true,
            postProcessEnabled = false,
            isPinned = true
        ),
        LaunchProfileEntity(
            name = "Shutoko Midnight Touge",
            carName = "Nissan Skyline GT-R R34",
            carId = "ks_nissan_skyline_r34",
            trackName = "Shutoko Revival Project",
            trackId = "shuto_revival_project_beta",
            launchMode = LaunchMode.CONTENT_MANAGER_URI.name,
            targetApp = TargetBridgeApp.STEAM_LINK.name,
            graphicsPreset = GraphicsPreset.BALANCED_900P.name,
            controlScheme = ControlScheme.ANALOG_SLIDER.name,
            hostIp = "192.168.1.100",
            serverHttpPort = 8081,
            serverGamePort = 9600,
            winlatorResolution = "1600x900",
            dxvkHud = false,
            box64DynarecLevel = 2,
            fpsLock = 60,
            shadowQuality = 1024,
            aaSamples = 2,
            reflectionFaces = 2,
            smokeEnabled = true,
            postProcessEnabled = true,
            isPinned = false
        ),
        LaunchProfileEntity(
            name = "Nordschleife 30FPS Thermal Safe",
            carName = "Ferrari 488 GT3",
            carId = "ks_ferrari_488_gt3",
            trackName = "Nürburgring Nordschleife",
            trackId = "ks_nordschleife",
            launchMode = LaunchMode.WINLATOR_CONTAINER.name,
            targetApp = TargetBridgeApp.WINLATOR.name,
            graphicsPreset = GraphicsPreset.WINLATOR_540P.name,
            controlScheme = ControlScheme.GYRO_WHEEL.name,
            hostIp = "127.0.0.1",
            winlatorResolution = "960x540",
            dxvkHud = true,
            box64DynarecLevel = 2,
            fpsLock = 30,
            shadowQuality = 0,
            aaSamples = 1,
            reflectionFaces = 0,
            smokeEnabled = false,
            postProcessEnabled = false,
            isPinned = false
        )
    )
}
