package com.example.bridge

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.example.data.model.LaunchMode
import com.example.data.model.LaunchProfileEntity
import com.example.data.model.TargetBridgeApp

data class InstalledBridgeInfo(
    val app: TargetBridgeApp,
    val isInstalled: Boolean,
    val matchedPackage: String?
)

data class LaunchArtifacts(
    val launchScriptBat: String,
    val videoIni: String,
    val raceIni: String,
    val controlsIni: String,
    val acManagerUri: String,
    val steamUri: String
)

sealed interface BridgeLaunchResult {
    data class Launched(val appName: String, val packageName: String) : BridgeLaunchResult
    data class OpenedUri(val uri: String) : BridgeLaunchResult
    data class AppNotInstalled(val app: TargetBridgeApp, val storeUrl: String) : BridgeLaunchResult
    data class Failed(val reason: String) : BridgeLaunchResult
}

object AndroidBridgeLauncher {

    fun scanInstalledBridges(context: Context): List<InstalledBridgeInfo> {
        val pm = context.packageManager
        return TargetBridgeApp.entries.map { target ->
            val matched = target.packageNames.firstOrNull { pkg -> isPackageInstalled(pm, pkg) }
            InstalledBridgeInfo(
                app = target,
                isInstalled = matched != null,
                matchedPackage = matched
            )
        }
    }

    private fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun launchProfile(context: Context, profile: LaunchProfileEntity): BridgeLaunchResult {
        val mode = profile.modeEnum()
        val target = profile.targetAppEnum()

        if (mode == LaunchMode.CONTENT_MANAGER_URI) {
            val cmUri = buildAcManagerUri(profile)
            val cmIntent = Intent(Intent.ACTION_VIEW, Uri.parse(cmUri)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (cmIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(cmIntent)
                return BridgeLaunchResult.OpenedUri(cmUri)
            }
        }

        if (target == TargetBridgeApp.STEAM_APP) {
            val steamUri = "steam://run/244210"
            val steamIntent = Intent(Intent.ACTION_VIEW, Uri.parse(steamUri)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (steamIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(steamIntent)
                return BridgeLaunchResult.OpenedUri(steamUri)
            }
        }

        val pm = context.packageManager
        for (pkg in target.packageNames) {
            val launchIntent = pm.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                return BridgeLaunchResult.Launched(target.displayName, pkg)
            }
        }

        val fallbackUrl = when (target) {
            TargetBridgeApp.MOONLIGHT -> "https://play.google.com/store/apps/details?id=com.limelight"
            TargetBridgeApp.STEAM_LINK -> "https://play.google.com/store/apps/details?id=com.valvesoftware.steamlink"
            TargetBridgeApp.PARSEC -> "https://play.google.com/store/apps/details?id=tv.parsec.client"
            TargetBridgeApp.STEAM_APP -> "https://play.google.com/store/apps/details?id=com.valvesoftware.android.steam.community"
            TargetBridgeApp.WINLATOR -> "https://github.com/brunodev85/winlator/releases"
            TargetBridgeApp.GAMEHUB -> "https://gamehub.xiaoji.com/"
            TargetBridgeApp.TERMUX -> "https://github.com/termux/termux-app/releases"
        }
        return BridgeLaunchResult.AppNotInstalled(target, fallbackUrl)
    }

    fun openExternalUrl(context: Context, url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun shareTextConfig(context: Context, title: String, content: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        val chooser = Intent.createChooser(sendIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun buildAcManagerUri(profile: LaunchProfileEntity): String {
        return "acmanager://race/online?ip=${profile.hostIp}&httpPort=${profile.serverHttpPort}"
    }

    fun buildLaunchArtifacts(profile: LaunchProfileEntity): LaunchArtifacts {
        val parts = profile.winlatorResolution.split("x")
        val width = parts.getOrNull(0)?.toIntOrNull() ?: 1280
        val height = parts.getOrNull(1)?.toIntOrNull() ?: 720
        val fpsCapMs = when (profile.fpsLock) {
            30 -> 33
            60 -> 16
            else -> 0
        }
        val hudFlag = if (profile.dxvkHud) "fps,frametimes,gpuload" else "0"
        val refreshRate = if (profile.fpsLock == 30) 30 else 60
        val dxvkFrameRate = if (profile.fpsLock > 0) profile.fpsLock else 0

        val bat = buildString {
            appendLine("@echo off")
            appendLine("REM Generated by AC Launcher Android (${profile.name})")
            appendLine("set DXVK_HUD=$hudFlag")
            appendLine("set DXVK_ASYNC=1")
            appendLine("set DXVK_FRAME_RATE=$dxvkFrameRate")
            appendLine("set BOX64_DYNAREC=1")
            appendLine("set BOX64_DYNAREC_STRONGMEM=${profile.box64DynarecLevel}")
            appendLine("set MESA_GL_VERSION_OVERRIDE=4.6")
            appendLine("echo Starting Assetto Corsa: ${profile.carName} @ ${profile.trackName} (${if (profile.fpsLock > 0) "${profile.fpsLock} FPS Lock" else "Unlocked FPS"})")
            appendLine("start \"\" \"acs.exe\"")
        }

        val videoIni = buildString {
            appendLine("[VIDEO]")
            appendLine("FULLSCREEN=1")
            appendLine("ANISOTROPIC=${if (profile.aaSamples >= 4) 8 else 4}")
            appendLine("AASAMPLES=${profile.aaSamples}")
            appendLine("VSYNC=0")
            appendLine("AAQUALITY=0")
            appendLine("SHADOW_MAP_SIZE=${profile.shadowQuality}")
            appendLine("DISABLE_LEGACY_HDR=${if (profile.postProcessEnabled) 0 else 1}")
            appendLine("FPS_CAP_MS=$fpsCapMs")
            appendLine("WIDTH=$width")
            appendLine("HEIGHT=$height")
            appendLine("INDEX=0")
            appendLine("REFRESH=$refreshRate")
            appendLine()
            appendLine("[POST_PROCESS]")
            appendLine("ENABLED=${if (profile.postProcessEnabled) 1 else 0}")
            appendLine("HEAT_SHIMMER=${if (profile.postProcessEnabled) 1 else 0}")
            appendLine("RAYS_OF_GOD=0")
            appendLine("FXAA=${if (profile.aaSamples > 1) 1 else 0}")
            appendLine()
            appendLine("[CAMERA]")
            appendLine("MODE=DEFAULT")
            appendLine()
            appendLine("[EFFECTS]")
            appendLine("MOTION_BLUR=0")
            appendLine("FXAA=${if (profile.aaSamples > 1) 1 else 0}")
            appendLine("SMOKE=${if (profile.smokeEnabled) 1 else 0}")
            appendLine("RENDER_SMOKE_IN_MIRROR=0")
            appendLine()
            appendLine("[CUBEMAP]")
            appendLine("SIZE=${if (profile.reflectionFaces > 0) 512 else 256}")
            appendLine("FACES_PER_FRAME=${profile.reflectionFaces}")
            appendLine("FARPLANE=${if (profile.reflectionFaces > 0) 400 else 150}")
        }

        val raceIni = buildString {
            appendLine("[RACE]")
            appendLine("MODEL=${profile.carId}")
            appendLine("MODEL_CONFIG=")
            appendLine("SKIN=00_default")
            appendLine("TRACK=${profile.trackId}")
            appendLine("CONFIG_TRACK=")
            appendLine("CARS=1")
            appendLine("PENALTIES=1")
            appendLine("FIXED_SETUP=0")
            appendLine()
            appendLine("[SESSION_0]")
            appendLine("NAME=Practice")
            appendLine("TYPE=1")
            appendLine("DURATION_MINUTES=0")
            appendLine("SPAWN_SET=PIT")
            appendLine()
            appendLine("[REMOTE]")
            appendLine("ACTIVE=${if (profile.modeEnum() == LaunchMode.CONTENT_MANAGER_URI) 1 else 0}")
            appendLine("SERVER_IP=${profile.hostIp}")
            appendLine("SERVER_PORT=${profile.serverGamePort}")
            appendLine("SERVER_HTTP_PORT=${profile.serverHttpPort}")
        }

        val controlMode = profile.controlEnum()
        val controlsIni = buildString {
            appendLine("[HEADER]")
            appendLine("INPUT_METHOD=${controlMode.acInputMethod}")
            appendLine()
            appendLine("[KEYBOARD]")
            appendLine("MINIMUM_STEERING=0.15")
            appendLine("STEERING_SPEED=1.75")
            appendLine("STEERING_OPPOSITE_DIRECTION_SPEED=2.5")
            appendLine("MOUSE_STEER=0")
            appendLine("GAS=0x26")
            appendLine("BRAKE=0x28")
            appendLine("LEFT=0x25")
            appendLine("RIGHT=0x27")
            appendLine("HANDBRAKE=0x20")
            appendLine()
            appendLine("[X360]")
            appendLine("STEER_THUMB=LEFT")
            appendLine("STEER_DEADZONE=0.08")
            appendLine("SPEED_SENSITIVITY=0.45")
            appendLine("STEER_FILTER=0.8")
        }

        return LaunchArtifacts(
            launchScriptBat = bat,
            videoIni = videoIni,
            raceIni = raceIni,
            controlsIni = controlsIni,
            acManagerUri = buildAcManagerUri(profile),
            steamUri = "steam://run/244210"
        )
    }
}
