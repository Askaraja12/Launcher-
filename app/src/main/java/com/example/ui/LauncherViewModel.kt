package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bridge.AcFolderScanner
import com.example.bridge.AcScannedLibrary
import com.example.bridge.AcServerInfo
import com.example.bridge.AcTelemetryClient
import com.example.bridge.AndroidBridgeLauncher
import com.example.bridge.BridgeLaunchResult
import com.example.bridge.GyroWheelController
import com.example.bridge.GyroWheelState
import com.example.bridge.HostProbeResult
import com.example.bridge.InstalledBridgeInfo
import com.example.bridge.LaunchArtifacts
import com.example.bridge.NetworkBridgeClient
import com.example.bridge.ScannedAcCar
import com.example.bridge.ScannedAcTrack
import com.example.bridge.TelemetryConnectionState
import com.example.data.local.AcDatabase
import com.example.data.local.BridgeSettings
import com.example.data.local.BridgeSettingsDataStore
import com.example.data.model.ControlScheme
import com.example.data.model.GraphicsPreset
import com.example.data.model.LaunchMode
import com.example.data.model.LaunchProfileEntity
import com.example.data.model.TargetBridgeApp
import com.example.data.repository.LauncherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MissingBridgePrompt(
    val app: TargetBridgeApp,
    val storeUrl: String,
    val profileName: String
)

data class PaddockStatusUi(
    val installedBridges: List<InstalledBridgeInfo> = emptyList(),
    val isScanningFolder: Boolean = false,
    val scannedLibrary: AcScannedLibrary? = null,
    val folderScanError: String? = null,
    val isProbingHost: Boolean = false,
    val hostProbeResult: HostProbeResult? = null,
    val serverInfo: AcServerInfo? = null,
    val serverError: String? = null,
    val wolMessage: String? = null,
    val statusBanner: String? = null,
    val missingBridgePrompt: MissingBridgePrompt? = null,
    val activeArtifactsProfile: LaunchProfileEntity? = null,
    val activeArtifacts: LaunchArtifacts? = null
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: LauncherRepository
    private val networkClient = NetworkBridgeClient()
    private val telemetryClient = AcTelemetryClient(viewModelScope)
    private val wheelController = GyroWheelController(application, viewModelScope)

    private val _selectedProfileId = MutableStateFlow<Long?>(null)
    private val _paddockStatus = MutableStateFlow(PaddockStatusUi())
    val paddockStatus: StateFlow<PaddockStatusUi> = _paddockStatus.asStateFlow()

    val profiles: StateFlow<List<LaunchProfileEntity>>
    val activeProfile: StateFlow<LaunchProfileEntity?>
    val bridgeSettings: StateFlow<BridgeSettings>

    val telemetryState: StateFlow<TelemetryConnectionState> = telemetryClient.state
    val wheelState: StateFlow<GyroWheelState> = wheelController.state

    init {
        val db = AcDatabase.getInstance(application)
        val settingsStore = BridgeSettingsDataStore(application)
        repository = LauncherRepository(db.launchProfileDao(), settingsStore)

        profiles = repository.profiles.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        activeProfile = combine(profiles, _selectedProfileId) { list, selectedId ->
            list.firstOrNull { it.id == selectedId } ?: list.firstOrNull()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

        bridgeSettings = repository.settings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = BridgeSettings()
        )

        viewModelScope.launch {
            repository.ensureDefaultProfiles()
            val initialSettings = repository.settings.first()
            wheelController.setControlScheme(initialSettings.controlSchemeEnum())
            if (initialSettings.acFolderUri.isNotBlank()) {
                scanSavedFolder(Uri.parse(initialSettings.acFolderUri))
            }
        }
        viewModelScope.launch {
            bridgeSettings.collect { settings ->
                wheelController.updateCalibration(
                    lockDegrees = settings.wheelLockDegrees,
                    sens = settings.gyroSensitivity,
                    haptic = settings.hapticFeedback
                )
            }
        }
        refreshInstalledBridges()
    }

    fun refreshInstalledBridges() {
        val bridges = AndroidBridgeLauncher.scanInstalledBridges(getApplication())
        _paddockStatus.value = _paddockStatus.value.copy(installedBridges = bridges)
    }

    fun onAcFolderSelected(treeUri: Uri) {
        val app = getApplication<Application>()
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            app.contentResolver.takePersistableUriPermission(treeUri, flags)
        }
        viewModelScope.launch {
            scanSavedFolder(treeUri, persistSelection = true)
        }
    }

    fun rescanAcFolder() {
        val uriStr = bridgeSettings.value.acFolderUri
        if (uriStr.isBlank()) return
        viewModelScope.launch {
            scanSavedFolder(Uri.parse(uriStr))
        }
    }

    fun clearAcFolder() {
        viewModelScope.launch {
            repository.updateAcFolder("", "")
            _paddockStatus.value = _paddockStatus.value.copy(
                scannedLibrary = null,
                folderScanError = null,
                statusBanner = "Tautan folder Assetto Corsa dihapus"
            )
        }
    }

    private suspend fun scanSavedFolder(treeUri: Uri, persistSelection: Boolean = false) {
        _paddockStatus.value = _paddockStatus.value.copy(
            isScanningFolder = true,
            folderScanError = null
        )
        val result = AcFolderScanner.scanAcFolder(getApplication(), treeUri)
        result.onSuccess { lib ->
            if (persistSelection) {
                repository.updateAcFolder(lib.treeUri, lib.folderName)
            }
            _paddockStatus.value = _paddockStatus.value.copy(
                isScanningFolder = false,
                scannedLibrary = lib,
                folderScanError = null,
                statusBanner = if (persistSelection) lib.scanNote else _paddockStatus.value.statusBanner
            )
        }.onFailure { err ->
            _paddockStatus.value = _paddockStatus.value.copy(
                isScanningFolder = false,
                folderScanError = err.localizedMessage ?: "Gagal membaca folder yang dipilih"
            )
        }
    }

    fun createOrUpdateLocalProfileFromScan(car: ScannedAcCar, track: ScannedAcTrack) {
        viewModelScope.launch {
            val newProfile = LaunchProfileEntity(
                name = "${car.name} @ ${track.name}",
                carName = car.name,
                carId = car.id,
                trackName = track.name,
                trackId = track.id,
                launchMode = LaunchMode.WINLATOR_CONTAINER.name,
                targetApp = TargetBridgeApp.WINLATOR.name,
                graphicsPreset = GraphicsPreset.WINLATOR_720P.name,
                controlScheme = bridgeSettings.value.activeControlScheme,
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
            )
            val savedId = repository.upsertProfile(newProfile)
            _selectedProfileId.value = savedId
            _paddockStatus.value = _paddockStatus.value.copy(
                statusBanner = "Profil lokal \"${newProfile.name}\" dibuat dari file game Anda"
            )
        }
    }

    fun updateActiveGraphicsAndControl(updated: LaunchProfileEntity) {
        viewModelScope.launch {
            repository.upsertProfile(updated)
            repository.updateControlScheme(updated.controlEnum())
            wheelController.setControlScheme(updated.controlEnum())
            _paddockStatus.value = _paddockStatus.value.copy(
                statusBanner = "Grafik (${if (updated.fpsLock > 0) "${updated.fpsLock} FPS" else "Unlimited"}) & kontrol disimpan"
            )
        }
    }

    fun selectProfile(id: Long) {
        _selectedProfileId.value = id
    }

    fun saveProfile(profile: LaunchProfileEntity) {
        viewModelScope.launch {
            val savedId = repository.upsertProfile(profile)
            _selectedProfileId.value = savedId
            _paddockStatus.value = _paddockStatus.value.copy(
                statusBanner = "Profil \"${profile.name}\" disimpan"
            )
        }
    }

    fun deleteProfile(id: Long) {
        viewModelScope.launch {
            repository.deleteProfile(id)
            if (_selectedProfileId.value == id) {
                _selectedProfileId.value = null
            }
        }
    }

    fun togglePin(profile: LaunchProfileEntity) {
        viewModelScope.launch {
            repository.togglePin(profile.id, !profile.isPinned)
        }
    }

    fun launchProfile(profile: LaunchProfileEntity) {
        viewModelScope.launch {
            val folderUriStr = bridgeSettings.value.acFolderUri
            var applyNote: String? = null
            if (folderUriStr.isNotBlank() && profile.modeEnum() == LaunchMode.WINLATOR_CONTAINER) {
                AcFolderScanner.applyProfileToAcFolder(
                    getApplication(),
                    Uri.parse(folderUriStr),
                    profile
                ).onSuccess { msg ->
                    applyNote = msg
                }
            }

            val result = AndroidBridgeLauncher.launchProfile(getApplication(), profile)
            repository.markLaunched(profile.id)

            when (result) {
                is BridgeLaunchResult.Launched -> {
                    val prefix = if (applyNote != null) "$applyNote • " else ""
                    _paddockStatus.value = _paddockStatus.value.copy(
                        statusBanner = "${prefix}Membuka ${result.appName} untuk ${profile.name}"
                    )
                }
                is BridgeLaunchResult.OpenedUri -> {
                    _paddockStatus.value = _paddockStatus.value.copy(
                        statusBanner = "Deep-link dikirim: ${result.uri}"
                    )
                }
                is BridgeLaunchResult.AppNotInstalled -> {
                    _paddockStatus.value = _paddockStatus.value.copy(
                        statusBanner = applyNote,
                        missingBridgePrompt = MissingBridgePrompt(
                            app = result.app,
                            storeUrl = result.storeUrl,
                            profileName = profile.name
                        )
                    )
                }
                is BridgeLaunchResult.Failed -> {
                    _paddockStatus.value = _paddockStatus.value.copy(
                        statusBanner = result.reason
                    )
                }
            }
        }
    }

    fun applyProfileToScannedFolderOnly(profile: LaunchProfileEntity) {
        val folderUriStr = bridgeSettings.value.acFolderUri
        if (folderUriStr.isBlank()) {
            _paddockStatus.value = _paddockStatus.value.copy(
                statusBanner = "Pilih folder Assetto Corsa Anda terlebih dahulu"
            )
            return
        }
        viewModelScope.launch {
            AcFolderScanner.applyProfileToAcFolder(
                getApplication(),
                Uri.parse(folderUriStr),
                profile
            ).onSuccess { msg ->
                _paddockStatus.value = _paddockStatus.value.copy(statusBanner = msg)
            }.onFailure { err ->
                _paddockStatus.value = _paddockStatus.value.copy(
                    statusBanner = "Gagal menulis ke folder AC: ${err.localizedMessage}"
                )
            }
        }
    }

    fun dismissMissingBridgePrompt() {
        _paddockStatus.value = _paddockStatus.value.copy(missingBridgePrompt = null)
    }

    fun openArtifactsDialog(profile: LaunchProfileEntity) {
        val artifacts = AndroidBridgeLauncher.buildLaunchArtifacts(profile)
        _paddockStatus.value = _paddockStatus.value.copy(
            activeArtifactsProfile = profile,
            activeArtifacts = artifacts
        )
    }

    fun closeArtifactsDialog() {
        _paddockStatus.value = _paddockStatus.value.copy(
            activeArtifactsProfile = null,
            activeArtifacts = null
        )
    }

    fun clearBanner() {
        _paddockStatus.value = _paddockStatus.value.copy(statusBanner = null, wolMessage = null)
    }

    fun updateHostConfig(ip: String, mac: String, telemetryPort: Int, controllerPort: Int) {
        viewModelScope.launch {
            repository.updateHostConfig(ip, mac, telemetryPort, controllerPort)
            _paddockStatus.value = _paddockStatus.value.copy(
                statusBanner = "Konfigurasi host $ip disimpan"
            )
        }
    }

    fun probePcAndAcServer(ip: String, httpPort: Int, telemetryPort: Int) {
        viewModelScope.launch {
            _paddockStatus.value = _paddockStatus.value.copy(
                isProbingHost = true,
                serverError = null,
                serverInfo = null
            )
            val tcpResult = networkClient.probeHostTcp(ip, httpPort)
            val fallbackProbe = if (!tcpResult.reachable && httpPort != 47989) {
                networkClient.probeHostTcp(ip, 47989)
            } else {
                tcpResult
            }
            val serverResult = networkClient.queryAcServerInfo(ip, httpPort)
            _paddockStatus.value = _paddockStatus.value.copy(
                isProbingHost = false,
                hostProbeResult = fallbackProbe,
                serverInfo = serverResult.getOrNull(),
                serverError = serverResult.exceptionOrNull()?.localizedMessage
            )
        }
    }

    fun sendWakeOnLan(macAddress: String) {
        viewModelScope.launch {
            val res = networkClient.sendWakeOnLan(macAddress)
            _paddockStatus.value = _paddockStatus.value.copy(
                wolMessage = res.getOrElse { it.localizedMessage ?: "Gagal kirim WoL" }
            )
        }
    }

    // Telemetry Controls
    fun connectTelemetry(ip: String, port: Int) {
        telemetryClient.connect(ip, port)
    }

    fun disconnectTelemetry() {
        telemetryClient.disconnect()
    }

    // Controller & Gyro Wheel Controls
    fun selectControlScheme(scheme: ControlScheme) {
        wheelController.setControlScheme(scheme)
        viewModelScope.launch {
            repository.updateControlScheme(scheme)
            activeProfile.value?.let { current ->
                repository.upsertProfile(current.copy(controlScheme = scheme.name))
            }
        }
    }

    fun scanPhysicalGamepads() {
        wheelController.scanGamepads()
    }

    fun toggleGyroSensor(enable: Boolean) {
        if (enable) wheelController.startSensor() else wheelController.stopSensor()
    }

    fun recenterGyroWheel() {
        wheelController.recenterZero()
    }

    fun setManualSteer(normalized: Float) {
        wheelController.setManualSteer(normalized)
    }

    fun setThrottle(value: Float) {
        wheelController.setThrottle(value)
    }

    fun setBrake(value: Float) {
        wheelController.setBrake(value)
    }

    fun setHandbrake(active: Boolean) {
        wheelController.setHandbrake(active)
    }

    fun setPedals(throttle: Float, brake: Float) {
        wheelController.setPedals(throttle, brake)
    }

    fun shiftGear(delta: Int) {
        wheelController.shiftGear(delta)
    }

    fun toggleHeadlights() {
        wheelController.toggleHeadlights()
    }

    fun cycleCamera() {
        wheelController.cycleCamera()
    }

    fun triggerCarReset() {
        wheelController.triggerCarReset()
    }

    fun updateWheelCalibration(lockDegrees: Float, sensitivity: Float, haptic: Boolean) {
        wheelController.updateCalibration(lockDegrees, sensitivity, haptic)
        viewModelScope.launch {
            repository.updateWheelConfig(lockDegrees, sensitivity, haptic)
        }
    }

    fun toggleWheelUdpBroadcast(enable: Boolean) {
        if (enable) {
            val settings = bridgeSettings.value
            wheelController.startUdpBroadcast(settings.pcHostIp, settings.controllerUdpPort)
        } else {
            wheelController.stopUdpBroadcast()
        }
    }

    override fun onCleared() {
        super.onCleared()
        telemetryClient.disconnect()
        wheelController.stopSensor()
        wheelController.stopUdpBroadcast()
    }
}
