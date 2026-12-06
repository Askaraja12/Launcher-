package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.bridge.AndroidBridgeLauncher
import com.example.data.model.GraphicsPreset
import com.example.data.model.LaunchMode
import com.example.data.model.LaunchProfileEntity
import com.example.data.model.TargetBridgeApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("AC Launcher", appName)
  }

  @Test
  fun `buildLaunchArtifacts produces valid Winlator bat and AC ini files`() {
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
}
