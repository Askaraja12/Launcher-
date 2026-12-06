package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Garage
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Garage
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.LauncherViewModel
import com.example.ui.components.ArtifactsExporterDialog
import com.example.ui.components.MissingBridgeDialog
import com.example.ui.screens.GyroWheelScreen
import com.example.ui.screens.PaddockScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.TelemetryScreen
import com.example.ui.theme.AcLauncherTheme
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.CorsaRosso
import com.example.ui.theme.TextSecondary

const val ROUTE_PADDOCK = "paddock"
const val ROUTE_PROFILES = "profiles"
const val ROUTE_TELEMETRY = "telemetry"
const val ROUTE_WHEEL = "wheel"

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val destinations = listOf(
    NavDestination(ROUTE_PADDOCK, "Paddock", Icons.Filled.Flag, Icons.Outlined.Flag, "nav_paddock"),
    NavDestination(ROUTE_PROFILES, "Profil", Icons.Filled.Garage, Icons.Outlined.Garage, "nav_profiles"),
    NavDestination(ROUTE_TELEMETRY, "Telemetri", Icons.Filled.Speed, Icons.Outlined.Speed, "nav_telemetry"),
    NavDestination(ROUTE_WHEEL, "Kontrol", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports, "nav_wheel")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AcLauncherTheme {
                AcLauncherApp()
            }
        }
    }
}

@Composable
fun AcLauncherApp(viewModel: LauncherViewModel = viewModel()) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_PADDOCK

    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val paddockStatus by viewModel.paddockStatus.collectAsStateWithLifecycle()
    val settings by viewModel.bridgeSettings.collectAsStateWithLifecycle()
    val telemetryState by viewModel.telemetryState.collectAsStateWithLifecycle()
    val wheelState by viewModel.wheelState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(paddockStatus.statusBanner) {
        val msg = paddockStatus.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = CarbonVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = CarbonSurface,
                        tonalElevation = 0.dp
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CorsaRosso,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = CarbonElevated,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = CarbonSurface
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CorsaRosso,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = CarbonElevated,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_PADDOCK,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_PADDOCK) {
                        PaddockScreen(
                            profiles = profiles,
                            activeProfile = activeProfile,
                            status = paddockStatus,
                            settings = settings,
                            onSelectProfile = viewModel::selectProfile,
                            onLaunchProfile = viewModel::launchProfile,
                            onOpenArtifacts = viewModel::openArtifactsDialog,
                            onRescanBridges = viewModel::refreshInstalledBridges,
                            onSaveHostConfig = viewModel::updateHostConfig,
                            onProbeHost = viewModel::probePcAndAcServer,
                            onSendWol = viewModel::sendWakeOnLan,
                            onOpenTelemetryTab = { navigateTo(ROUTE_TELEMETRY) },
                            onOpenWheelTab = { navigateTo(ROUTE_WHEEL) },
                            onFolderSelected = viewModel::onAcFolderSelected,
                            onRescanFolder = viewModel::rescanAcFolder,
                            onClearFolder = viewModel::clearAcFolder,
                            onCreateProfileFromScan = viewModel::createOrUpdateLocalProfileFromScan,
                            onApplyProfileToFolder = viewModel::applyProfileToScannedFolderOnly,
                            onUpdateActiveProfile = viewModel::updateActiveGraphicsAndControl
                        )
                    }
                    composable(ROUTE_PROFILES) {
                        ProfilesScreen(
                            profiles = profiles,
                            activeProfileId = activeProfile?.id,
                            defaultHostIp = settings.pcHostIp,
                            onSelectAndLaunch = { profile ->
                                viewModel.selectProfile(profile.id)
                                viewModel.launchProfile(profile)
                            },
                            onSaveProfile = viewModel::saveProfile,
                            onDeleteProfile = viewModel::deleteProfile,
                            onTogglePin = viewModel::togglePin,
                            onOpenArtifacts = viewModel::openArtifactsDialog
                        )
                    }
                    composable(ROUTE_TELEMETRY) {
                        TelemetryScreen(
                            telemetryState = telemetryState,
                            settings = settings,
                            onConnect = viewModel::connectTelemetry,
                            onDisconnect = viewModel::disconnectTelemetry
                        )
                    }
                    composable(ROUTE_WHEEL) {
                        GyroWheelScreen(
                            wheelState = wheelState,
                            settings = settings,
                            onSelectControlScheme = viewModel::selectControlScheme,
                            onScanGamepads = viewModel::scanPhysicalGamepads,
                            onToggleSensor = viewModel::toggleGyroSensor,
                            onRecenter = viewModel::recenterGyroWheel,
                            onSetManualSteer = viewModel::setManualSteer,
                            onSetThrottle = viewModel::setThrottle,
                            onSetBrake = viewModel::setBrake,
                            onSetHandbrake = viewModel::setHandbrake,
                            onShiftGear = viewModel::shiftGear,
                            onToggleHeadlights = viewModel::toggleHeadlights,
                            onCycleCamera = viewModel::cycleCamera,
                            onResetCar = viewModel::triggerCarReset,
                            onUpdateCalibration = viewModel::updateWheelCalibration,
                            onToggleUdpBroadcast = viewModel::toggleWheelUdpBroadcast
                        )
                    }
                }
            }
        }
    }

    paddockStatus.missingBridgePrompt?.let { prompt ->
        MissingBridgeDialog(
            prompt = prompt,
            onDismiss = viewModel::dismissMissingBridgePrompt,
            onExportConfigInstead = {
                activeProfile?.let(viewModel::openArtifactsDialog)
            }
        )
    }

    val artifactsProfile = paddockStatus.activeArtifactsProfile
    val artifacts = paddockStatus.activeArtifacts
    if (artifactsProfile != null && artifacts != null) {
        ArtifactsExporterDialog(
            profile = artifactsProfile,
            artifacts = artifacts,
            onDismiss = viewModel::closeArtifactsDialog
        )
    }
}
