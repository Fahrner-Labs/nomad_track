package com.fahrnerlabs.nomadtrack.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.fahrnerlabs.nomadtrack.diagnostics.DiagnosticsScreen
import com.fahrnerlabs.nomadtrack.evidence.StayDetailScreen
import com.fahrnerlabs.nomadtrack.permission.PermissionOnboardingScreen
import com.fahrnerlabs.nomadtrack.permission.rememberLocationPermissionsState
import com.fahrnerlabs.nomadtrack.ui.screens.OverviewScreen
import com.fahrnerlabs.nomadtrack.ui.screens.SettingsScreen
import com.fahrnerlabs.nomadtrack.ui.screens.StatsScreen
import com.fahrnerlabs.nomadtrack.ui.screens.StaysScreen
import com.fahrnerlabs.nomadtrack.ui.viewmodel.OverviewViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.ExportStatus
import com.fahrnerlabs.nomadtrack.viewmodel.SettingsViewModel
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock

@Composable
fun NomadTrackNavHost(
    navController: NavHostController,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = NomadTrackRoute.Overview,
        modifier = modifier,
    ) {
        composable<NomadTrackRoute.Overview> {
            val viewModel: OverviewViewModel = koinViewModel()
            val state by viewModel.state.collectAsStateWithLifecycle()
            OverviewScreen(
                state = state,
                onSeeAllStaysClick = { navController.navigate(NomadTrackRoute.Stays) },
                on183DayCardClick = { navController.navigate(NomadTrackRoute.Stats) },
                onSchengenCardClick = { navController.navigate(NomadTrackRoute.Stats) },
                onStayClick = { stayId -> navController.navigate(NomadTrackRoute.StayDetail(stayId)) },
                contentPadding = contentPadding,
            )
        }
        composable<NomadTrackRoute.Stays> {
            StaysScreen(contentPadding = contentPadding)
        }
        composable<NomadTrackRoute.Stats> {
            StatsScreen(contentPadding = contentPadding)
        }
        composable<NomadTrackRoute.Settings> {
            SettingsRoute(
                navController = navController,
                contentPadding = contentPadding,
            )
        }
        composable<NomadTrackRoute.PermissionOnboarding> {
            PermissionOnboardingScreen(
                onFinished = { navController.popBackStack() },
                contentPadding = contentPadding,
            )
        }
        composable<NomadTrackRoute.Diagnostics> {
            DiagnosticsScreen(
                onBack = { navController.popBackStack() },
                contentPadding = contentPadding,
            )
        }
        composable<NomadTrackRoute.StayDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<NomadTrackRoute.StayDetail>()
            StayDetailScreen(
                stayId = route.stayId,
                onBack = { navController.popBackStack() },
                contentPadding = contentPadding,
            )
        }
    }
}

@Composable
private fun SettingsRoute(
    navController: NavHostController,
    contentPadding: PaddingValues,
) {
    val settingsVm: SettingsViewModel = koinViewModel()
    val isTracking by settingsVm.isTracking.collectAsStateWithLifecycle()
    val exportStatus by settingsVm.exportStatus.collectAsStateWithLifecycle()
    val permissions = rememberLocationPermissionsState()

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri -> uri?.let(settingsVm::exportToCsv) }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri -> uri?.let(settingsVm::exportToPdf) }

    SettingsScreen(
        isTrackingEnabled = isTracking,
        hasAllPermissions = permissions.isFullyGranted,
        exportInProgress = exportStatus is ExportStatus.InProgress,
        exportMessage = exportStatus.toMessage(),
        onToggleTracking = settingsVm::setTrackingEnabled,
        onSetupTrackingClick = { navController.navigate(NomadTrackRoute.PermissionOnboarding) },
        onDiagnosticsClick = { navController.navigate(NomadTrackRoute.Diagnostics) },
        onExportCsvClick = { csvLauncher.launch(defaultFilename("csv")) },
        onExportPdfClick = { pdfLauncher.launch(defaultFilename("pdf")) },
        contentPadding = contentPadding,
    )
}

private fun ExportStatus.toMessage(): String? = when (this) {
    ExportStatus.Idle, ExportStatus.InProgress -> null
    is ExportStatus.Success -> "Saved $count stays ✓"
    is ExportStatus.Failed -> "Failed: $message"
}

private fun defaultFilename(extension: String): String {
    val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    return "nomadtrack-stays-$today.$extension"
}
