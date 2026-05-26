package com.fahrnerlabs.nomadtrack.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.fahrnerlabs.nomadtrack.diagnostics.DiagnosticsScreen
import com.fahrnerlabs.nomadtrack.permission.PermissionOnboardingScreen
import com.fahrnerlabs.nomadtrack.permission.rememberLocationPermissionsState
import com.fahrnerlabs.nomadtrack.ui.screens.OverviewScreen
import com.fahrnerlabs.nomadtrack.ui.screens.SettingsScreen
import com.fahrnerlabs.nomadtrack.ui.screens.StatsScreen
import com.fahrnerlabs.nomadtrack.ui.screens.StaysScreen
import com.fahrnerlabs.nomadtrack.ui.viewmodel.OverviewViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.SettingsViewModel
import org.koin.compose.viewmodel.koinViewModel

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
            val settingsVm: SettingsViewModel = koinViewModel()
            val isTracking by settingsVm.isTracking.collectAsStateWithLifecycle()
            val permissions = rememberLocationPermissionsState()
            SettingsScreen(
                isTrackingEnabled = isTracking,
                hasAllPermissions = permissions.isFullyGranted,
                onToggleTracking = settingsVm::setTrackingEnabled,
                onSetupTrackingClick = { navController.navigate(NomadTrackRoute.PermissionOnboarding) },
                onDiagnosticsClick = { navController.navigate(NomadTrackRoute.Diagnostics) },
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
    }
}
