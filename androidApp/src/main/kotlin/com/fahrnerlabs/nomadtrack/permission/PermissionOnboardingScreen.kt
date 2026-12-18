package com.fahrnerlabs.nomadtrack.permission

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.components.CountrySearchSheet
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.screens.OnboardingWelcomeScreen
import com.fahrnerlabs.nomadtrack.viewmodel.BaselineResolveState
import com.fahrnerlabs.nomadtrack.viewmodel.OnboardingViewModel
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

private const val PAGE_WELCOME = 0
private const val PAGE_BASELINE = 1
private const val PAGE_COUNT = 2

@Composable
fun PermissionOnboardingScreen(
    onFinished: () -> Unit,
    onRestoreFromBackup: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val permissions = rememberLocationPermissionsState()
    val onboardingVm: OnboardingViewModel = koinViewModel()
    val baselineState by onboardingVm.state.collectAsStateWithLifecycle()
    val hasExistingData by onboardingVm.hasExistingData.collectAsStateWithLifecycle()
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    var permissionPermanentlyDenied by rememberSaveable { mutableStateOf(false) }
    var showCountryPicker by rememberSaveable { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            LocationPermissionsState.read(context).foregroundGranted
        if (granted) {
            permissionDenied = false
            permissionPermanentlyDenied = false
            onboardingVm.resolveCurrentCountry()
        } else {
            permissionDenied = true
            permissionPermanentlyDenied = !context.canAskForForegroundAgain()
        }
    }

    LaunchedEffect(permissions.foregroundGranted) {
        if (permissions.foregroundGranted) {
            permissionDenied = false
            permissionPermanentlyDenied = false
        }
    }

    val useCurrentLocation: () -> Unit = {
        if (permissions.foregroundGranted) {
            onboardingVm.resolveCurrentCountry()
        } else if (permissionPermanentlyDenied) {
            context.openAppSettings()
        } else {
            locationLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }
    val retryResolve: () -> Unit = {
        if (permissions.foregroundGranted) onboardingVm.resolveCurrentCountry() else useCurrentLocation()
    }

    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val current = pagerState.currentPage
    val baselineReady = baselineState is BaselineResolveState.Confirmed ||
        baselineState is BaselineResolveState.Skipped

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .statusBarsPadding(),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            key = { it },
        ) { page ->
            if (page == PAGE_WELCOME) {
                OnboardingWelcomeScreen(
                    hasData = hasExistingData,
                    onStartFresh = {
                        scope.launch { pagerState.animateScrollToPage(PAGE_BASELINE) }
                    },
                    onRestore = onRestoreFromBackup,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                OnboardingBaselineScreen(
                    state = baselineState,
                    permissionDenied = permissionDenied,
                    permissionPermanentlyDenied = permissionPermanentlyDenied,
                    actions = OnboardingBaselineActions(
                        onUseCurrentLocation = useCurrentLocation,
                        onPickCountry = { showCountryPicker = true },
                        onConfirm = onboardingVm::confirmBaseline,
                        onRetryResolve = retryResolve,
                        onSkip = onboardingVm::skip,
                        onOpenSettings = context::openAppSettings,
                    ),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        if (current != PAGE_WELCOME) {
            OnboardingNav(
                current = current,
                finishEnabled = baselineReady,
                onBack = { scope.launch { pagerState.animateScrollToPage(current - 1) } },
                onFinish = onFinished,
            )
        }
    }

    if (showCountryPicker) {
        CountrySearchSheet(
            currentSelection = null,
            title = stringResource(R.string.onboarding_baseline_pick_country),
            onDismiss = { showCountryPicker = false },
            onSelect = { code ->
                if (code != null) onboardingVm.selectCountry(code)
            },
        )
    }
}

@Composable
private fun OnboardingNav(
    current: Int,
    finishEnabled: Boolean,
    onBack: () -> Unit,
    onFinish: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(PAGE_COUNT) { index ->
                val selected = index == current
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (selected) 9.dp else 7.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (current > 0) {
                NomadButton(
                    text = stringResource(R.string.onboarding_back),
                    onClick = onBack,
                    style = NomadButtonStyle.Quiet,
                )
            } else {
                Spacer(Modifier.width(1.dp))
            }
            NomadButton(
                text = stringResource(R.string.onboarding_finish_setup),
                onClick = onFinish,
                enabled = finishEnabled,
            )
        }
    }
}
