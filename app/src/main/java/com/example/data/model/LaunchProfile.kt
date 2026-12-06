package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class LaunchMode(val label: String, val subtitle: String) {
    PC_STREAMING("PC Streaming", "Main dari PC via Moonlight / Steam Link / Parsec"),
    WINLATOR_CONTAINER("Winlator / Box64", "Jalankan container Windows di HP Android"),
    CONTENT_MANAGER_URI("Content Manager", "Deep-link sesi langsung ke AC / Server Online")
}

enum class TargetBridgeApp(
    val displayName: String,
    val packageNames: List<String>,
    val category: String
) {
    MOONLIGHT("Moonlight", listOf("com.limelight", "com.limelight.noir"), "PC Stream"),
    STEAM_LINK("Steam Link", listOf("com.valvesoftware.steamlink"), "PC Stream"),
    PARSEC("Parsec", listOf("tv.parsec.client"), "PC Stream"),
    STEAM_APP("Steam URI", listOf("com.valvesoftware.android.steam.community"), "Deep Link"),
    WINLATOR(
        "Winlator",
        listOf("com.winlator", "com.winlator.debug", "com.winlator.frost", "com.winlator.cmod", "app.winlator", "com.micewine.app", "com.horizon.emu"),
        "Container"
    ),
    GAMEHUB("GameHub", listOf("com.xiaoji.egggame"), "Container"),
    TERMUX("Termux Box64", listOf("com.termux"), "Container")
}

enum class GraphicsPreset(
    val displayName: String,
    val resolution: String,
    val fpsTarget: Int,
    val shadowRes: Int,
    val aaSamples: Int,
    val reflectionsFaces: Int,
    val smokeEnabled: Boolean,
    val postProcess: Boolean
) {
    ULTRA_STREAM("Ultra (PC Stream)", "1920x1080", 60, 2048, 4, 6, true, true),
    BALANCED_900P("High / Medium 900p", "1600x900", 60, 1024, 2, 2, true, true),
    WINLATOR_720P("Winlator 720p (60 FPS)", "1280x720", 60, 512, 1, 1, true, false),
    WINLATOR_540P("Low / 30 FPS Hemat", "960x540", 30, 0, 1, 0, false, false)
}

enum class ControlScheme(val displayName: String, val acInputMethod: String) {
    TOUCH_WHEEL("Setir Sentuh (Layar)", "WHEEL"),
    TOUCH_BUTTONS("Tombol Kiri / Kanan + Gas/Rem", "KEYBOARD"),
    ANALOG_SLIDER("Analog Setir + Gas/Rem", "WHEEL"),
    GYRO_WHEEL("Setir Gyro (Miring HP)", "WHEEL"),
    GAMEPAD("Gamepad Fisik / Bluetooth", "XBOX360")
}

@Entity(tableName = "launch_profiles")
data class LaunchProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val carName: String,
    val carId: String,
    val trackName: String,
    val trackId: String,
    val launchMode: String = LaunchMode.PC_STREAMING.name,
    val targetApp: String = TargetBridgeApp.MOONLIGHT.name,
    val graphicsPreset: String = GraphicsPreset.ULTRA_STREAM.name,
    val controlScheme: String = ControlScheme.TOUCH_BUTTONS.name,
    val hostIp: String = "192.168.1.100",
    val macAddress: String = "",
    val serverHttpPort: Int = 8081,
    val serverGamePort: Int = 9600,
    val telemetryPort: Int = 9996,
    val winlatorResolution: String = "1280x720",
    val dxvkHud: Boolean = true,
    val box64DynarecLevel: Int = 2,
    val fpsLock: Int = 60, // 30, 60, or 0 (Unlocked)
    val shadowQuality: Int = 1024, // 0, 512, 1024, 2048
    val aaSamples: Int = 1, // 1, 2, 4
    val reflectionFaces: Int = 1, // 0, 1, 2, 6
    val smokeEnabled: Boolean = true,
    val postProcessEnabled: Boolean = false,
    val lastLaunchedAt: Long? = null,
    val isPinned: Boolean = false
) {
    fun modeEnum(): LaunchMode =
        LaunchMode.entries.firstOrNull { it.name == launchMode } ?: LaunchMode.PC_STREAMING

    fun targetAppEnum(): TargetBridgeApp =
        TargetBridgeApp.entries.firstOrNull { it.name == targetApp } ?: TargetBridgeApp.MOONLIGHT

    fun graphicsEnum(): GraphicsPreset =
        GraphicsPreset.entries.firstOrNull { it.name == graphicsPreset } ?: GraphicsPreset.ULTRA_STREAM

    fun controlEnum(): ControlScheme =
        ControlScheme.entries.firstOrNull { it.name == controlScheme } ?: ControlScheme.TOUCH_BUTTONS
}
