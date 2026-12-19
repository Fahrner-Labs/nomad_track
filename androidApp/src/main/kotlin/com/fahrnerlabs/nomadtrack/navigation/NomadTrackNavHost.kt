package com.fahrnerlabs.nomadtrack.navigation

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.fahrnerlabs.nomadtrack.util.openWithViewer
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import com.fahrnerlabs.nomadtrack.diagnostics.DiagnosticsScreen
import com.fahrnerlabs.nomadtrack.diagnostics.TrackingHealthScreen
import com.fahrnerlabs.nomadtrack.evidence.StayDetailScreen
import com.fahrnerlabs.nomadtrack.permission.PermissionOnboardingScreen
import com.fahrnerlabs.nomadtrack.permission.TrackingSetupScreen
import com.fahrnerlabs.nomadtrack.domain.tracking.TrackingController
import com.fahrnerlabs.nomadtrack.restore.RestoreRoute
import com.fahrnerlabs.nomadtrack.profile.PersonalDocumentDetailScreen
import com.fahrnerlabs.nomadtrack.profile.PersonalDocumentEditorScreen
import com.fahrnerlabs.nomadtrack.share.ShareReceiverScreen
import androidx.fragment.app.FragmentActivity
import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.applock.AppLockAuthenticator
import com.fahrnerlabs.nomadtrack.applock.AppLockManager
import com.fahrnerlabs.nomadtrack.R
import androidx.compose.ui.res.stringResource
import org.koin.compose.koinInject
import com.fahrnerlabs.nomadtrack.permission.rememberLocationPermissionsState
import com.fahrnerlabs.nomadtrack.ui.components.LocalAnimatedContentScope
import com.fahrnerlabs.nomadtrack.ui.components.LocalSharedTransitionScope
import com.fahrnerlabs.nomadtrack.ui.screens.OverviewScreen
import com.fahrnerlabs.nomadtrack.ui.screens.OverviewScreenActions
import com.fahrnerlabs.nomadtrack.ui.screens.CountryDetailScreen
import com.fahrnerlabs.nomadtrack.ui.screens.CountryDetailScreenActions
import com.fahrnerlabs.nomadtrack.ui.screens.ProfileScreen
import com.fahrnerlabs.nomadtrack.ui.screens.ProfileScreenActions
import com.fahrnerlabs.nomadtrack.ui.screens.RemindersAndWarningsActions
import com.fahrnerlabs.nomadtrack.ui.screens.RemindersAndWarningsScreen
import com.fahrnerlabs.nomadtrack.ui.screens.RemindersAndWarningsUi
import com.fahrnerlabs.nomadtrack.ui.screens.AppLockActions
import com.fahrnerlabs.nomadtrack.ui.screens.AppLockScreen
import com.fahrnerlabs.nomadtrack.ui.screens.AppLockUi
import com.fahrnerlabs.nomadtrack.ui.screens.BackupAndExportActions
import com.fahrnerlabs.nomadtrack.ui.screens.BackupAndExportScreen
import com.fahrnerlabs.nomadtrack.ui.screens.BackupAndExportUi
import com.fahrnerlabs.nomadtrack.ui.screens.PickerHandoffKind
import com.fahrnerlabs.nomadtrack.ui.screens.RulesActions
import com.fahrnerlabs.nomadtrack.ui.screens.RulesScreen
import com.fahrnerlabs.nomadtrack.ui.screens.RulesUi
import com.fahrnerlabs.nomadtrack.ui.screens.SystemPickerHandoffUi
import com.fahrnerlabs.nomadtrack.ui.screens.SettingsActions
import com.fahrnerlabs.nomadtrack.ui.screens.SettingsScreen
import com.fahrnerlabs.nomadtrack.ui.screens.SettingsUi
import com.fahrnerlabs.nomadtrack.ui.screens.StatsScreen
import com.fahrnerlabs.nomadtrack.ui.screens.StatsScreenActions
import com.fahrnerlabs.nomadtrack.ui.screens.StaysScreen
import com.fahrnerlabs.nomadtrack.ui.screens.VisasScreen
import com.fahrnerlabs.nomadtrack.ui.screens.VisasScreenActions
import com.fahrnerlabs.nomadtrack.ui.viewmodel.OverviewViewModel
import com.fahrnerlabs.nomadtrack.ui.viewmodel.CountryDetailViewModel
import com.fahrnerlabs.nomadtrack.ui.viewmodel.ProfileViewModel
import com.fahrnerlabs.nomadtrack.ui.viewmodel.StatsViewModel
import com.fahrnerlabs.nomadtrack.ui.viewmodel.StaysViewModel
import com.fahrnerlabs.nomadtrack.ui.viewmodel.VisasViewModel
import com.fahrnerlabs.nomadtrack.planner.PlannerScreen
import com.fahrnerlabs.nomadtrack.planner.PlannerScreenActions
import com.fahrnerlabs.nomadtrack.planner.PlannedTripEditorScreen
import com.fahrnerlabs.nomadtrack.viewmodel.PlannerViewModel
import com.fahrnerlabs.nomadtrack.visa.VisaDetailScreen
import com.fahrnerlabs.nomadtrack.visa.VisaEditorScreen
import com.fahrnerlabs.nomadtrack.viewmodel.BackupStatus
import com.fahrnerlabs.nomadtrack.viewmodel.ExportStatus
import com.fahrnerlabs.nomadtrack.viewmodel.RemindersAndWarningsViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.SettingsViewModel
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun NomadTrackNavHost(
    navController: NavHostController,
    contentPadding: PaddingValues,
    pagerState: PagerState,
    startDestination: NomadTrackRoute = NomadTrackRoute.Home,
    modifier: Modifier = Modifier,
) {
    SharedTransitionLayout {
        val sharedScope = this
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = modifier,
            // Shared-axis X motion: forward navigation (and moving to a
            // higher-index bottom tab) slides left; back / lower tab slides
            // right. Tab order drives direction so switching Today→Trips→Visas
            // reads as lateral movement. Shared-element flag/hero transitions
            // still fly on top of the slide.
            // Detail screens push over the Home shell: new screen slides in from
            // the right, back reverses. (Lateral tab motion is the pager's job.)
            enterTransition = {
                slideInHorizontally(tween(NAV_ANIM_MS)) { full -> full } + fadeIn(tween(NAV_ANIM_MS))
            },
            exitTransition = {
                slideOutHorizontally(tween(NAV_ANIM_MS)) { full -> -full / 4 } + fadeOut(tween(NAV_ANIM_MS))
            },
            popEnterTransition = {
                slideInHorizontally(tween(NAV_ANIM_MS)) { full -> -full / 4 } + fadeIn(tween(NAV_ANIM_MS))
            },
            popExitTransition = {
                slideOutHorizontally(tween(NAV_ANIM_MS)) { full -> full } + fadeOut(tween(NAV_ANIM_MS))
            },
        ) {
        composable<NomadTrackRoute.Home> {
            // Provide the Home destination's shared-transition + animated-content
            // scopes to the pager pages so the country-flag shared element still
            // flies from Today/Visas into a detail screen (the pager pages aren't
            // their own NavHost destinations, so they'd otherwise lack a scope).
            CompositionLocalProvider(
                LocalSharedTransitionScope provides sharedScope,
                LocalAnimatedContentScope provides this,
            ) {
                HomePager(
                    pagerState = pagerState,
                    navController = navController,
                    contentPadding = contentPadding,
                )
            }
        }
        composable<NomadTrackRoute.Stays> { backStackEntry ->
            CompositionLocalProvider(
                LocalSharedTransitionScope provides sharedScope,
                LocalAnimatedContentScope provides this,
            ) {
                val route = backStackEntry.toRoute<NomadTrackRoute.Stays>()
                val staysVm: StaysViewModel = koinViewModel()
                val state by staysVm.state.collectAsStateWithLifecycle()
                val busy by staysVm.busy.collectAsStateWithLifecycle()
                StaysScreen(
                    state = state,
                    busy = busy,
                    onBack = { navController.popBackStack() },
                    onStayClick = { stayId -> navController.navigate(NomadTrackRoute.StayDetail(stayId)) },
                    initialAttention = route.attention,
                    onAddStay = { country, entry, exit, notes, onResult ->
                        staysVm.addManualStay(country, entry, exit, notes, onResult)
                    },
                    contentPadding = contentPadding,
                )
            }
        }
        composable<NomadTrackRoute.Stats> {
            val statsVm: StatsViewModel = koinViewModel()
            val state by statsVm.state.collectAsStateWithLifecycle()
            val busy by statsVm.busy.collectAsStateWithLifecycle()
            StatsScreen(
                state = state,
                busy = busy,
                actions = StatsScreenActions(
                    onBack = { navController.popBackStack() },
                    onCheckTrackingClick = { navController.navigate(NomadTrackRoute.TrackingHealth) },
                    onAddStay = { country, entry, exit, notes, onResult ->
                        statsVm.addManualStay(country, entry, exit, notes, onResult)
                    },
                ),
                contentPadding = contentPadding,
            )
        }
        composable<NomadTrackRoute.VisaDetail>(
            deepLinks = listOf(
                navDeepLink<NomadTrackRoute.VisaDetail>(basePath = "nomadtrack://visa-detail"),
            ),
        ) { backStackEntry ->
            CompositionLocalProvider(
                LocalSharedTransitionScope provides sharedScope,
                LocalAnimatedContentScope provides this,
            ) {
                val route = backStackEntry.toRoute<NomadTrackRoute.VisaDetail>()
                VisaDetailScreen(
                    visaId = route.visaId,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate(NomadTrackRoute.VisaEditor(id)) },
                    contentPadding = contentPadding,
                )
            }
        }
        composable<NomadTrackRoute.VisaEditor>(
            deepLinks = listOf(
                navDeepLink<NomadTrackRoute.VisaEditor>(basePath = "nomadtrack://visa-editor"),
            ),
        ) { backStackEntry ->
            val route = backStackEntry.toRoute<NomadTrackRoute.VisaEditor>()
            VisaEditorScreen(
                visaId = route.visaId,
                initialCountryCode = route.initialCountryCode,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
                contentPadding = contentPadding,
            )
        }
        composable<NomadTrackRoute.Profile> {
            val profileVm: ProfileViewModel = koinViewModel()
            val state by profileVm.state.collectAsStateWithLifecycle()
            ProfileScreen(
                state = state,
                actions = ProfileScreenActions(
                    onDocumentClick = { id ->
                        navController.navigate(NomadTrackRoute.PersonalDocumentDetail(id))
                    },
                    onAddDocumentClick = {
                        navController.navigate(NomadTrackRoute.PersonalDocumentEditor())
                    },
                    onStatsClick = { navController.navigate(NomadTrackRoute.Stats) },
                    onSettingsClick = { navController.navigate(NomadTrackRoute.Settings) },
                    onBack = { navController.popBackStack() },
                ),
                contentPadding = contentPadding,
            )
        }
        composable<NomadTrackRoute.PersonalDocumentDetail>(
            deepLinks = listOf(
                navDeepLink<NomadTrackRoute.PersonalDocumentDetail>(
                    basePath = "nomadtrack://personal-document-detail",
                ),
            ),
        ) { backStackEntry ->
            val route = backStackEntry.toRoute<NomadTrackRoute.PersonalDocumentDetail>()
            PersonalDocumentDetailScreen(
                documentId = route.documentId,
                onBack = { navController.popBackStack() },
                onEdit = { id ->
                    navController.navigate(NomadTrackRoute.PersonalDocumentEditor(id))
                },
                contentPadding = contentPadding,
            )
        }
        composable<NomadTrackRoute.PersonalDocumentEditor> { backStackEntry ->
            val route = backStackEntry.toRoute<NomadTrackRoute.PersonalDocumentEditor>()
            PersonalDocumentEditorScreen(
                documentId = route.documentId,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
                contentPadding = contentPadding,
            )
        }
        // Planner is a pager page now, not a standalone screen. This entry only
        // exists so the `nomadtrack://planner` notification deep link still
        // resolves: it bounces to the Home shell and swipes to the Trips page.
        composable<NomadTrackRoute.Planner>(
            deepLinks = listOf(
                navDeepLink<NomadTrackRoute.Planner>(basePath = "nomadtrack://planner"),
            ),
        ) {
            LaunchedEffect(Unit) {
                navController.navigate(NomadTrackRoute.Home) {
                    popUpTo(NomadTrackRoute.Planner) { inclusive = true }
                    launchSingleTop = true
                }
                pagerState.animateScrollToPage(PLANNER_PAGE)
            }
        }
        composable<NomadTrackRoute.PlannedTripEditor> { backStackEntry ->
            val route = backStackEntry.toRoute<NomadTrackRoute.PlannedTripEditor>()
            PlannedTripEditorScreen(
                tripId = route.tripId,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
                contentPadding = contentPadding,
            )
        }
        composable<NomadTrackRoute.Settings> {
            SettingsRoute(navController = navController, contentPadding = contentPadding)
        }
        composable<NomadTrackRoute.Rules> {
            RulesRoute(navController = navController, contentPadding = contentPadding)
        }
        composable<NomadTrackRoute.AppLock> {
            AppLockRoute(navController = navController, contentPadding = contentPadding)
        }
        composable<NomadTrackRoute.BackupAndExport> {
            BackupAndExportRoute(navController = navController, contentPadding = contentPadding)
        }
        composable<NomadTrackRoute.RemindersAndWarnings> {
            RemindersAndWarningsRoute(navController = navController, contentPadding = contentPadding)
        }
        composable<NomadTrackRoute.About> {
            com.fahrnerlabs.nomadtrack.legal.AboutScreen(
                appVersion = com.fahrnerlabs.nomadtrack.BuildConfig.VERSION_NAME,
                onBack = { navController.popBackStack() },
                contentPadding = contentPadding,
            )
        }
        composable<NomadTrackRoute.PermissionOnboarding> {
            val userPrefs = org.koin.compose.koinInject<
                com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences,
                >()
            PermissionOnboardingScreen(
                onFinished = {
                    // Mark the user as past the gate. On future cold starts the
                    // root composable will route them straight to Overview.
                    userPrefs.setOnboardingCompleted(true)
                    if (!navController.popBackStack()) {
                        navController.navigate(NomadTrackRoute.Home) {
                            popUpTo(NomadTrackRoute.PermissionOnboarding) { inclusive = true }
                        }
                    }
                },
                onRestoreFromBackup = { navController.navigate(NomadTrackRoute.Restore(fromOnboarding = true)) },
                contentPadding = contentPadding,
            )
        }
        composable<NomadTrackRoute.TrackingSetup> { backStackEntry ->
            val route = backStackEntry.toRoute<NomadTrackRoute.TrackingSetup>()
            val trackingController = koinInject<TrackingController>()
            TrackingSetupScreen(
                onClose = {
                    if (!navController.popBackStack()) {
                        navController.navigate(NomadTrackRoute.Home) {
                            popUpTo<NomadTrackRoute.TrackingSetup> { inclusive = true }
                        }
                    }
                },
                onStartTracking = trackingController::start,
                contentPadding = contentPadding,
                startAtBattery = route.startAtBattery,
            )
        }
        composable<NomadTrackRoute.Restore> {
            RestoreRoute(navController = navController, contentPadding = contentPadding)
        }
        composable<NomadTrackRoute.Diagnostics> {
            DiagnosticsScreen(
                onBack = { navController.popBackStack() },
                contentPadding = contentPadding,
            )
        }
        composable<NomadTrackRoute.TrackingHealth> {
            TrackingHealthScreen(
                onBack = { navController.popBackStack() },
                onFixPermissions = { navController.navigate(NomadTrackRoute.TrackingSetup()) },
                onFixBatteryOptimization = {
                    navController.navigate(NomadTrackRoute.TrackingSetup(startAtBattery = true))
                },
                onOpenRecentPings = { navController.navigate(NomadTrackRoute.Diagnostics) },
                contentPadding = contentPadding,
            )
        }
        composable<NomadTrackRoute.StayDetail> { backStackEntry ->
            CompositionLocalProvider(
                LocalSharedTransitionScope provides sharedScope,
                LocalAnimatedContentScope provides this,
            ) {
            val route = backStackEntry.toRoute<NomadTrackRoute.StayDetail>()
            StayDetailScreen(
                stayId = route.stayId,
                onBack = { navController.popBackStack() },
                onVisaClick = { visaId ->
                    navController.navigate(NomadTrackRoute.VisaDetail(visaId))
                },
                onAddVisaClick = { countryCode ->
                    navController.navigate(
                        NomadTrackRoute.VisaEditor(initialCountryCode = countryCode),
                    )
                },
                onCountryClick = { code -> navController.navigate(NomadTrackRoute.CountryDetail(code)) },
                contentPadding = contentPadding,
            )
            }
        }
        composable<NomadTrackRoute.ShareReceiver>(
            deepLinks = listOf(
                navDeepLink<NomadTrackRoute.ShareReceiver>(basePath = "nomadtrack://share-receiver"),
            ),
        ) {
            ShareReceiverScreen(
                onClose = {
                    if (!navController.popBackStack()) {
                        navController.navigate(NomadTrackRoute.Home) {
                            popUpTo(NomadTrackRoute.Home) { inclusive = true }
                        }
                    }
                },
                onAttachedToStay = { stayId ->
                    navController.navigate(NomadTrackRoute.StayDetail(stayId)) {
                        popUpTo(NomadTrackRoute.Home)
                    }
                },
                onAttachedToDocument = { documentId ->
                    navController.navigate(NomadTrackRoute.PersonalDocumentDetail(documentId)) {
                        popUpTo(NomadTrackRoute.Home)
                    }
                },
                contentPadding = contentPadding,
            )
        }
        composable<NomadTrackRoute.CountryDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<NomadTrackRoute.CountryDetail>()
            val viewModel: CountryDetailViewModel = koinViewModel(
                parameters = { org.koin.core.parameter.parametersOf(route.countryCode) },
            )
            val state by viewModel.state.collectAsStateWithLifecycle()
            val busy by viewModel.busy.collectAsStateWithLifecycle()
            CountryDetailScreen(
                state = state,
                busy = busy,
                actions = CountryDetailScreenActions(
                    onBack = { navController.popBackStack() },
                    onStayClick = { stayId -> navController.navigate(NomadTrackRoute.StayDetail(stayId)) },
                    onVisaClick = { visaId -> navController.navigate(NomadTrackRoute.VisaDetail(visaId)) },
                    onAddVisaClick = { countryCode ->
                        navController.navigate(
                            NomadTrackRoute.VisaEditor(initialCountryCode = countryCode),
                        )
                    },
                    onAddStay = { country, entry, exit, notes, onResult ->
                        viewModel.addManualStay(country, entry, exit, notes, onResult)
                    },
                ),
                contentPadding = contentPadding,
            )
        }
        }
    }
}

private const val NAV_ANIM_MS = 300

// Pager page indices for the Home shell — one source of truth for the bottom
// nav, the deep-link redirect and the Stats→Trips jump.
const val OVERVIEW_PAGE = 0
const val PLANNER_PAGE = 1
const val VISAS_PAGE = 2
const val HOME_PAGE_COUNT = 3

/** Swipeable shell: Today / Trips / Visas as horizontally-paged tabs. */
@Composable
private fun HomePager(
    pagerState: PagerState,
    navController: NavHostController,
    contentPadding: PaddingValues,
) {
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        key = { page -> page },
    ) { page ->
        when (page) {
            OVERVIEW_PAGE -> OverviewPage(navController, contentPadding)
            PLANNER_PAGE -> PlannerPage(navController, contentPadding)
            VISAS_PAGE -> VisasPage(navController, contentPadding)
        }
    }
}

@Composable
private fun OverviewPage(navController: NavHostController, contentPadding: PaddingValues) {
    val viewModel: OverviewViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val clock: Clock = koinInject()
    OverviewScreen(
        state = state,
        busy = busy,
        clock = clock,
        actions = OverviewScreenActions(
            onSeeAllStaysClick = { navController.navigate(NomadTrackRoute.Stays()) },
            on183DayCardClick = { navController.navigate(NomadTrackRoute.Stats) },
            onSchengenCardClick = { navController.navigate(NomadTrackRoute.Stats) },
            onStayClick = { stayId -> navController.navigate(NomadTrackRoute.StayDetail(stayId)) },
            onCountryClick = { code -> navController.navigate(NomadTrackRoute.CountryDetail(code)) },
            onAddVisaClick = { countryCode ->
                navController.navigate(NomadTrackRoute.VisaEditor(initialCountryCode = countryCode))
            },
            onBackupStatusClick = { navController.navigate(NomadTrackRoute.Settings) },
            onWeakDaysClick = { navController.navigate(NomadTrackRoute.Stays(attention = true)) },
            onVisaExpiryClick = { visaId -> navController.navigate(NomadTrackRoute.VisaDetail(visaId)) },
            onPersonalDocumentClick = { id ->
                navController.navigate(NomadTrackRoute.PersonalDocumentDetail(id))
            },
            onProfileClick = { navController.navigate(NomadTrackRoute.Profile) },
            onSettingsClick = { navController.navigate(NomadTrackRoute.Settings) },
            onCheckTrackingClick = { navController.navigate(NomadTrackRoute.TrackingHealth) },
            onAddStay = { country, entry, exit, notes, onResult ->
                viewModel.addManualStay(country, entry, exit, notes, onResult)
            },
            onSetupTrackingClick = { navController.navigate(NomadTrackRoute.TrackingSetup()) },
        ),
        contentPadding = contentPadding,
    )
}

@Composable
private fun PlannerPage(navController: NavHostController, contentPadding: PaddingValues) {
    val viewModel: PlannerViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    PlannerScreen(
        state = state,
        actions = PlannerScreenActions(
            onAddTrip = { navController.navigate(NomadTrackRoute.PlannedTripEditor()) },
            onTripClick = { tripId -> navController.navigate(NomadTrackRoute.PlannedTripEditor(tripId)) },
            onVisaClick = { visaId -> navController.navigate(NomadTrackRoute.VisaDetail(visaId)) },
            onProfileClick = { navController.navigate(NomadTrackRoute.Profile) },
            onSettingsClick = { navController.navigate(NomadTrackRoute.Settings) },
        ),
        contentPadding = contentPadding,
    )
}

@Composable
private fun VisasPage(navController: NavHostController, contentPadding: PaddingValues) {
    val visasVm: VisasViewModel = koinViewModel()
    val state by visasVm.state.collectAsStateWithLifecycle()
    VisasScreen(
        state = state,
        actions = VisasScreenActions(
            onVisaClick = { visaId -> navController.navigate(NomadTrackRoute.VisaDetail(visaId)) },
            onPersonalDocumentClick = { documentId ->
                navController.navigate(NomadTrackRoute.PersonalDocumentDetail(documentId))
            },
            onAddVisaClick = { navController.navigate(NomadTrackRoute.VisaEditor()) },
            onProfileClick = { navController.navigate(NomadTrackRoute.Profile) },
            onSettingsClick = { navController.navigate(NomadTrackRoute.Settings) },
        ),
        contentPadding = contentPadding,
    )
}

@Composable
private fun RemindersAndWarningsRoute(
    navController: NavHostController,
    contentPadding: PaddingValues,
) {
    val viewModel: RemindersAndWarningsViewModel = koinViewModel()
    val permissions = rememberLocationPermissionsState()
    val warningLeads by viewModel.warningLeads.collectAsStateWithLifecycle()
    val documentRemindersEnabled by viewModel.documentRemindersEnabled.collectAsStateWithLifecycle()
    val visaRemindersEnabled by viewModel.visaRemindersEnabled.collectAsStateWithLifecycle()
    val tripVisaRemindersEnabled by viewModel.tripVisaRemindersEnabled.collectAsStateWithLifecycle()
    val limitRemindersEnabled by viewModel.limitRemindersEnabled.collectAsStateWithLifecycle()
    RemindersAndWarningsScreen(
        ui = RemindersAndWarningsUi(
            warningLeads = warningLeads,
            documentRemindersEnabled = documentRemindersEnabled,
            visaRemindersEnabled = visaRemindersEnabled,
            tripVisaRemindersEnabled = tripVisaRemindersEnabled,
            limitRemindersEnabled = limitRemindersEnabled,
            notificationsGranted = permissions.notificationsGranted,
        ),
        actions = RemindersAndWarningsActions(
            onWarningLeadChange = viewModel::setWarningLead,
            onResetWarningLeads = viewModel::resetWarningLeads,
            onDocumentRemindersChange = viewModel::setDocumentRemindersEnabled,
            onVisaRemindersChange = viewModel::setVisaRemindersEnabled,
            onTripVisaRemindersChange = viewModel::setTripVisaRemindersEnabled,
            onLimitRemindersChange = viewModel::setLimitRemindersEnabled,
            onBack = { navController.popBackStack() },
        ),
        contentPadding = contentPadding,
    )
}

@Composable
private fun SettingsRoute(
    navController: NavHostController,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val settingsVm: SettingsViewModel = koinViewModel()
    val fileLogWriter = koinInject<com.fahrnerlabs.nomadtrack.logging.FileLogWriter>()
    val noLogsMessage = stringResource(R.string.diag_no_logs)
    val deletedMessage = stringResource(R.string.settings_delete_all_done)
    val isTracking by settingsVm.isTracking.collectAsStateWithLifecycle()
    val homeCountryCode by settingsVm.homeCountryCode.collectAsStateWithLifecycle()
    val taxYearStartMonth by settingsVm.taxYearStartMonth.collectAsStateWithLifecycle()
    val useSimplifiedProjection by settingsVm.useSimplifiedProjection.collectAsStateWithLifecycle()
    val show183DayOnToday by settingsVm.show183DayOnToday.collectAsStateWithLifecycle()
    val showSchengenOnToday by settingsVm.showSchengenOnToday.collectAsStateWithLifecycle()
    val lastBackupAt by settingsVm.lastBackupAt.collectAsStateWithLifecycle()
    val verboseLogging by settingsVm.verboseLogging.collectAsStateWithLifecycle()
    val appLockEnabled by settingsVm.appLockEnabled.collectAsStateWithLifecycle()
    val appLockAvailable = remember { AppLockAuthenticator.isDeviceSecured(context) }
    val appLanguage = remember {
        com.fahrnerlabs.nomadtrack.backup.AndroidLocaleManagerAppLanguage(context).current()
    }
    val permissions = rememberLocationPermissionsState()
    val leads by koinInject<com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences>()
        .warningLeads.collectAsStateWithLifecycle()
    val localeSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { }

    SettingsScreen(
        ui = SettingsUi(
            isTrackingEnabled = isTracking,
            hasAllPermissions = permissions.isTrackingReady,
            batteryOptimizationIgnored = permissions.batteryOptimizationIgnored,
            homeCountryCode = homeCountryCode,
            taxYearStartMonth = taxYearStartMonth,
            useSimplifiedProjection = useSimplifiedProjection,
            show183DayOnToday = show183DayOnToday,
            showSchengenOnToday = showSchengenOnToday,
            warningLeads = leads,
            appLockAvailable = appLockAvailable,
            appLockEnabled = appLockEnabled,
            lastBackupAt = lastBackupAt,
            appVersion = com.fahrnerlabs.nomadtrack.BuildConfig.VERSION_NAME,
            appLanguage = appLanguage,
            verboseLogging = verboseLogging,
        ),
        actions = SettingsActions(
            onTrackingClick = { navController.navigate(NomadTrackRoute.TrackingHealth) },
            onRulesClick = { navController.navigate(NomadTrackRoute.Rules) },
            onRemindersClick = { navController.navigate(NomadTrackRoute.RemindersAndWarnings) },
            onBackupAndExportClick = { navController.navigate(NomadTrackRoute.BackupAndExport) },
            onAppLockClick = { navController.navigate(NomadTrackRoute.AppLock) },
            onLanguageClick = {
                val intent = Intent(
                    Settings.ACTION_APP_LOCALE_SETTINGS,
                    Uri.parse("package:${context.packageName}"),
                )
                runCatching { localeSettingsLauncher.launch(intent) }
            },
            onAboutClick = { navController.navigate(NomadTrackRoute.About) },
            onDeleteAllData = {
                settingsVm.deleteAllData {
                    android.widget.Toast.makeText(
                        context, deletedMessage, android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            },
            onVerboseLoggingChange = settingsVm::setVerboseLogging,
            onShareLogsClick = {
                com.fahrnerlabs.nomadtrack.logging.shareDiagnosticLog(
                    context, fileLogWriter.currentLogFile(), noLogsMessage,
                )
            },
            onBack = { navController.popBackStack() },
        ),
        contentPadding = contentPadding,
    )
}

@Composable
private fun RulesRoute(
    navController: NavHostController,
    contentPadding: PaddingValues,
) {
    val settingsVm: SettingsViewModel = koinViewModel()
    val homeCountryCode by settingsVm.homeCountryCode.collectAsStateWithLifecycle()
    val taxYearStartMonth by settingsVm.taxYearStartMonth.collectAsStateWithLifecycle()
    val show183DayOnToday by settingsVm.show183DayOnToday.collectAsStateWithLifecycle()
    val showSchengenOnToday by settingsVm.showSchengenOnToday.collectAsStateWithLifecycle()
    val useSimplifiedProjection by settingsVm.useSimplifiedProjection.collectAsStateWithLifecycle()
    RulesScreen(
        ui = RulesUi(
            homeCountryCode = homeCountryCode,
            taxYearStartMonth = taxYearStartMonth,
            show183DayOnToday = show183DayOnToday,
            showSchengenOnToday = showSchengenOnToday,
            useSimplifiedProjection = useSimplifiedProjection,
        ),
        actions = RulesActions(
            onHomeCountryChange = settingsVm::setHomeCountry,
            onTaxYearStartMonthChange = settingsVm::setTaxYearStartMonth,
            onShow183DayOnTodayChange = settingsVm::setShow183DayOnToday,
            onShowSchengenOnTodayChange = settingsVm::setShowSchengenOnToday,
            onUseSimplifiedProjectionChange = settingsVm::setUseSimplifiedProjection,
            onLimitWarningsClick = { navController.navigate(NomadTrackRoute.RemindersAndWarnings) },
            onBack = { navController.popBackStack() },
        ),
        contentPadding = contentPadding,
    )
}

@Composable
private fun AppLockRoute(
    navController: NavHostController,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val settingsVm: SettingsViewModel = koinViewModel()
    val appLockEnabled by settingsVm.appLockEnabled.collectAsStateWithLifecycle()
    val appLockTimeout by settingsVm.appLockTimeout.collectAsStateWithLifecycle()
    val appLockAvailable = remember { AppLockAuthenticator.isDeviceSecured(context) }
    // Both enabling AND disabling require the same auth round-trip: enabling
    // proves the unlock path works before it can lock the user out; disabling
    // stops anyone who finds the app open from quietly switching the lock off.
    val appLockManager: AppLockManager = koinInject()
    val lockConfirmTitle = stringResource(R.string.lock_prompt_confirm_title)
    val onAppLockEnabledChange: (Boolean) -> Unit = { desired ->
        val activity = context.findFragmentActivity()
        if (activity != null) {
            appLockManager.noteAuthStarted()
            AppLockAuthenticator.authenticate(activity, lockConfirmTitle) { ok ->
                appLockManager.noteAuthFinished()
                if (ok) settingsVm.setAppLockEnabled(desired)
            }
        }
    }
    AppLockScreen(
        ui = AppLockUi(
            available = appLockAvailable,
            enabled = appLockEnabled,
            timeout = appLockTimeout,
        ),
        actions = AppLockActions(
            onEnabledChange = onAppLockEnabledChange,
            onTimeoutChange = settingsVm::setAppLockTimeout,
            onBack = { navController.popBackStack() },
        ),
        contentPadding = contentPadding,
    )
}

@Composable
private fun BackupAndExportRoute(
    navController: NavHostController,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val settingsVm: SettingsViewModel = koinViewModel()
    val autoBackupEnabled by settingsVm.autoBackupEnabled.collectAsStateWithLifecycle()
    val autoBackupIntervalDays by settingsVm.autoBackupIntervalDays.collectAsStateWithLifecycle()
    val autoBackupFolderUri by settingsVm.autoBackupFolderUri.collectAsStateWithLifecycle()
    val pdfExportLanguage by settingsVm.pdfExportLanguage.collectAsStateWithLifecycle()
    val exportStatus by settingsVm.exportStatus.collectAsStateWithLifecycle()
    val backupStatus by settingsVm.backupStatus.collectAsStateWithLifecycle()
    var handoff by remember { mutableStateOf<SystemPickerHandoffUi?>(null) }
    var pendingPdfLanguage by remember { mutableStateOf(PdfExportLanguage.ENGLISH) }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri == null) {
            handoff = handoff?.copy(cancelled = true)
        } else {
            handoff = null
            settingsVm.exportToCsv(uri)
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        if (uri == null) {
            handoff = handoff?.copy(cancelled = true)
        } else {
            handoff = null
            settingsVm.exportToPdf(uri, pendingPdfLanguage)
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri == null) {
            handoff = handoff?.copy(cancelled = true)
        } else {
            handoff = null
            settingsVm.backupTo(uri)
        }
    }

    val autoBackupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
            settingsVm.setAutoBackupFolderUri(uri.toString())
        }
    }

    val exportUri = (exportStatus as? ExportStatus.Success)?.savedUri
    val backupUri = (backupStatus as? BackupStatus.ExportSuccess)?.savedUri

    BackupAndExportScreen(
        ui = BackupAndExportUi(
            autoBackupEnabled = autoBackupEnabled,
            autoBackupIntervalDays = autoBackupIntervalDays,
            autoBackupFolderLabel = autoBackupFolderUri?.let(::folderLabelFromTreeUri),
            exportInProgress = exportStatus is ExportStatus.InProgress,
            exportMessage = exportStatus.toMessage(),
            backupInProgress = backupStatus is BackupStatus.Exporting,
            backupMessage = backupStatus.toMessage(),
            pdfExportLanguage = pdfExportLanguage,
        ),
        actions = BackupAndExportActions(
            onAutoBackupEnabledChange = settingsVm::setAutoBackupEnabled,
            onAutoBackupIntervalChange = settingsVm::setAutoBackupIntervalDays,
            onAutoBackupFolderClick = { autoBackupFolderLauncher.launch(null) },
            onExportCsvClick = {
                handoff = SystemPickerHandoffUi(
                    kind = PickerHandoffKind.CSV,
                    fileName = defaultFilename("csv"),
                )
            },
            onExportPdfClick = { language ->
                pendingPdfLanguage = language
                handoff = SystemPickerHandoffUi(
                    kind = PickerHandoffKind.PDF,
                    fileName = defaultFilename("pdf"),
                )
            },
            onBackupClick = {
                handoff = SystemPickerHandoffUi(
                    kind = PickerHandoffKind.ZIP,
                    fileName = defaultFilename("zip", prefix = "nomadtrack-backup"),
                )
            },
            onRestoreClick = { navController.navigate(NomadTrackRoute.Restore()) },
            onCheckBackupClick = { navController.navigate(NomadTrackRoute.Restore()) },
            onOpenExport = exportUri?.let { uri -> { openSavedFile(context, uri) } },
            onOpenBackup = backupUri?.let { uri -> { openSavedFile(context, uri) } },
            onBack = { navController.popBackStack() },
        ),
        handoff = handoff,
        onHandoffChoose = choose@{
            val current = handoff ?: return@choose
            when (current.kind) {
                PickerHandoffKind.CSV -> csvLauncher.launch(current.fileName)
                PickerHandoffKind.PDF -> pdfLauncher.launch(current.fileName)
                PickerHandoffKind.ZIP -> backupLauncher.launch(current.fileName)
            }
        },
        onHandoffBack = { handoff = null },
        contentPadding = contentPadding,
    )
}

private fun ExportStatus.toMessage(): String? = when (this) {
    ExportStatus.Idle, ExportStatus.InProgress -> null
    is ExportStatus.Success -> "Saved $count stays ✓"
    is ExportStatus.Failed -> "Failed: $message"
}

private fun BackupStatus.toMessage(): String? = when (this) {
    BackupStatus.Idle -> null
    BackupStatus.Exporting -> "Building backup…"
    is BackupStatus.ExportSuccess -> backupCountsLine(
        verb = "Saved",
        counts = BackupCounts(stays, evidence, visas, visaEvidence, personalDocuments, personalDocumentEvidence, pings),
    )
    is BackupStatus.Failed -> "Failed: $message"
}

private data class BackupCounts(
    val stays: Int,
    val stayPhotos: Int,
    val visas: Int,
    val visaPhotos: Int,
    val documents: Int,
    val documentScans: Int,
    val pings: Int,
)

private fun backupCountsLine(verb: String, counts: BackupCounts): String {
    // Keep zero-count sections out of the line so it doesn't read like
    // "Saved 0 stays, 0 stay photos, 1 visa…". Drop nothing-counts in the
    // middle of the list when the user only stores some categories.
    val parts = buildList {
        add(counts.stays to "stays")
        add(counts.stayPhotos to "stay photos")
        add(counts.visas to "visas")
        add(counts.visaPhotos to "visa photos")
        add(counts.documents to "documents")
        add(counts.documentScans to "doc scans")
        add(counts.pings to "pings")
    }.filter { (count, _) -> count > 0 }
        .joinToString(separator = ", ") { (count, label) -> "$count $label" }
    return if (parts.isEmpty()) "$verb backup ✓" else "$verb $parts ✓"
}

private fun openSavedFile(context: android.content.Context, uri: Uri) =
    openWithViewer(context, uri)

private fun defaultFilename(extension: String, prefix: String = "nomadtrack-stays"): String {
    val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    return "$prefix-$today.$extension"
}

/**
 * Renders a tree URI as a friendly relative path the user can recognize. SAF
 * URIs look like `content://com.android.externalstorage.documents/tree/primary%3ADownload%2FBackups`
 * — extract the last path segment after `tree/`, URL-decode it, and trim the
 * "primary:" prefix that points at the device's internal storage.
 */
private fun folderLabelFromTreeUri(uri: String): String? {
    val parsed = runCatching { Uri.parse(uri) }.getOrNull() ?: return null
    val segment = parsed.lastPathSegment ?: return null
    return segment.removePrefix("primary:").ifBlank { "internal storage root" }
}

/** Unwraps ContextWrappers until the hosting FragmentActivity (MainActivity). */
private tailrec fun android.content.Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is android.content.ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}
