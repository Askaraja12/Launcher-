package com.example

import com.example.bridge.AcTelemetryFrame
import com.example.bridge.AndroidBridgeLauncher
import com.example.data.model.GraphicsPreset
import com.example.data.model.LaunchMode
import com.example.data.model.LaunchProfileEntity
import com.example.data.model.TargetBridgeApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun buildLaunchArtifacts_generatesValidBatAndIni() {
    val profile = LaunchProfileEntity(
      name = "Test Drift",
      carName = "Mazda RX-7",
      carId = "ks_mazda_rx7_tuned",
      trackName = "Drift",
      trackId = "drift",
      launchMode = LaunchMode.WINLATOR_CONTAINER.name,
      targetApp = TargetBridgeApp.WINLATOR.name,
      graphicsPreset = GraphicsPreset.WINLATOR_720P.name,
      hostIp = "192.168.1.50",
      winlatorResolution = "1280x720",
      dxvkHud = true,
      box64DynarecLevel = 3
    )

    val artifacts = AndroidBridgeLauncher.buildLaunchArtifacts(profile)
    assertTrue(artifacts.launchScriptBat.contains("BOX64_DYNAREC_STRONGMEM=3"))
    assertTrue(artifacts.launchScriptBat.contains("DXVK_HUD=fps,frametimes,gpuload"))
    assertTrue(artifacts.videoIni.contains("WIDTH=1280"))
    assertTrue(artifacts.videoIni.contains("HEIGHT=720"))
    assertTrue(artifacts.raceIni.contains("MODEL=ks_mazda_rx7_tuned"))
    assertTrue(artifacts.raceIni.contains("TRACK=drift"))
    assertEquals("acmanager://race/online?ip=192.168.1.50&httpPort=8081", artifacts.acManagerUri)
  }

  @Test
  fun telemetryFrame_mapsGearIndicesCorrectly() {
    assertEquals("R", AcTelemetryFrame(gear = 0).gearLabel)
    assertEquals("N", AcTelemetryFrame(gear = 1).gearLabel)
    assertEquals("1", AcTelemetryFrame(gear = 2).gearLabel)
    assertEquals("6", AcTelemetryFrame(gear = 7).gearLabel)
  }

  @Test
  fun folderScanner_prettifiesCarAndTrackIds() {
    assertEquals(
      "Porsche 911 Gt3 R 2016",
      com.example.bridge.AcFolderScanner.prettifyFolderId("ks_porsche_911_gt3_r_2016")
    )
    assertEquals(
      "Nordschleife",
      com.example.bridge.AcFolderScanner.prettifyFolderId("ks_nordschleife")
    )
  }

  @Test
  fun buildLaunchArtifacts_applies30FpsLockAndTouchControlsIni() {
    val profile = LaunchProfileEntity(
      name = "Low Spec 30FPS",
      carName = "Abarth 500",
      carId = "abarth500",
      trackName = "Magione",
      trackId = "magione",
      controlScheme = com.example.data.model.ControlScheme.TOUCH_BUTTONS.name,
      winlatorResolution = "960x540",
      fpsLock = 30,
      shadowQuality = 0,
      aaSamples = 1,
      smokeEnabled = false,
      postProcessEnabled = false
    )
    val artifacts = AndroidBridgeLauncher.buildLaunchArtifacts(profile)
    assertTrue(artifacts.launchScriptBat.contains("DXVK_FRAME_RATE=30"))
    assertTrue(artifacts.videoIni.contains("FPS_CAP_MS=33"))
    assertTrue(artifacts.videoIni.contains("SHADOW_MAP_SIZE=0"))
    assertTrue(artifacts.videoIni.contains("SMOKE=0"))
    assertTrue(artifacts.controlsIni.contains("INPUT_METHOD=KEYBOARD"))
  }
}
