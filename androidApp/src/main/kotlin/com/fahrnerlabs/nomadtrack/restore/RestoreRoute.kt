package com.fahrnerlabs.nomadtrack.restore

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.PaddingValues
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.navigation.NomadTrackRoute
import com.fahrnerlabs.nomadtrack.ui.model.RestoreUiState
import com.fahrnerlabs.nomadtrack.ui.screens.RestoreActions
import com.fahrnerlabs.nomadtrack.ui.screens.RestoreScreen
import com.fahrnerlabs.nomadtrack.viewmodel.RestoreViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private enum class PickerIntent { Initial, Replace }

@Composable
fun RestoreRoute(
    navController: NavHostController,
    contentPadding: PaddingValues,
) {
    val viewModel: RestoreViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val userPrefs = koinInject<UserPreferences>()
    var initialPickerLaunched by rememberSaveable { mutableStateOf(false) }
    var pickerIntent by remember { mutableStateOf(PickerIntent.Initial) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.inspect(uri)
        } else if (pickerIntent == PickerIntent.Initial) {
            navController.popBackStack()
        }
    }

    fun launchPicker(intent: PickerIntent) {
        pickerIntent = intent
        picker.launch(arrayOf("application/zip"))
    }

    LaunchedEffect(Unit) {
        if (!initialPickerLaunched) {
            initialPickerLaunched = true
            launchPicker(PickerIntent.Initial)
        }
    }

    RestoreScreen(
        ui = state,
        actions = RestoreActions(
            onBack = {
                if (state is RestoreUiState.Checking) viewModel.cancel()
                navController.popBackStack()
            },
            onCancelChecking = {
                viewModel.cancel()
                navController.popBackStack()
            },
            onChooseAnotherFile = { launchPicker(PickerIntent.Replace) },
            onRestore = viewModel::confirm,
            onRetry = viewModel::retry,
            onOpenToday = {
                userPrefs.setOnboardingCompleted(true)
                navController.navigateToToday()
            },
            onSetupTracking = {
                userPrefs.setOnboardingCompleted(true)
                navController.popRestoredShell()
                navController.navigate(NomadTrackRoute.TrackingSetup()) {
                    launchSingleTop = true
                }
            },
        ),
        contentPadding = contentPadding,
    )
}

internal fun NavHostController.navigateToToday() {
    popRestoredShell()
    navigate(NomadTrackRoute.Home) {
        launchSingleTop = true
    }
}

/**
 * Restore replaces every record with fresh IDs. Reuse of the pre-restore Home
 * entry would keep its screen ViewModels' cached lists (with the old IDs)
 * alive, so drop the shell and let the next destination build fresh state from
 * the database.
 */
private fun NavHostController.popRestoredShell() {
    if (!popBackStack(NomadTrackRoute.Home, inclusive = true)) {
        popBackStack(NomadTrackRoute.PermissionOnboarding, inclusive = true)
    }
}
