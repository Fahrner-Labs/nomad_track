package com.fahrnerlabs.nomadtrack

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.activity.compose.LocalActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.navigation.HOME_PAGE_COUNT
import com.fahrnerlabs.nomadtrack.navigation.NomadTrackNavHost
import com.fahrnerlabs.nomadtrack.navigation.NomadTrackRoute
import com.fahrnerlabs.nomadtrack.navigation.VISAS_PAGE
import com.fahrnerlabs.nomadtrack.ui.theme.LocalStatusThresholds
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.ui.viewmodel.BottomNavBadgesViewModel
import androidx.compose.ui.res.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlinx.coroutines.launch
import com.fahrnerlabs.nomadtrack.ui.components.NomadNavigationBar
import com.fahrnerlabs.nomadtrack.ui.model.NomadNavigationDestination
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons

private data class BottomTab(
    @StringRes val label: Int,
    val icon: ImageVector,
)

// Order matches the Home pager pages (OVERVIEW_PAGE / PLANNER_PAGE / VISAS_PAGE).
// Profile and Settings live in the account avatar (see AccountAvatarAction), so
// the bar stays at three swipeable destinations.
private val bottomTabs = listOf(
    BottomTab(R.string.shell_tab_today, NomadIcons.House),
    BottomTab(R.string.shell_tab_trips, NomadIcons.Luggage),
    BottomTab(R.string.shell_tab_visas, NomadIcons.IdCard),
)

@Composable
fun NomadTrackApp() {
    NomadTrackTheme {
        val userPrefs = koinInject<UserPreferences>()
        val onboardingCompleted by userPrefs.onboardingCompleted.collectAsStateWithLifecycle()
        val warningLeads by userPrefs.warningLeads.collectAsStateWithLifecycle()
        // First-launch gate: fresh installs (and devices where app data was
        // cleared) land on PermissionOnboarding; everyone else goes straight
        // to Today. The StateFlow seeds synchronously from SharedPreferences
        // so we don't flash an empty Today before redirecting.
        val startDestination: NomadTrackRoute = if (onboardingCompleted) {
            NomadTrackRoute.Home
        } else {
            NomadTrackRoute.PermissionOnboarding
        }
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = backStackEntry?.destination
        // Home hosts the swipeable Today/Trips/Visas pager. The bottom nav both
        // drives it (tap → animate to page) and follows it (swipe → highlight).
        val pagerState = rememberPagerState(pageCount = { HOME_PAGE_COUNT })
        val scope = rememberCoroutineScope()
        val onHome = currentDestination?.hasRoute(NomadTrackRoute.Home::class) == true
        // The permission wizard, guided tracking setup and restore from onboarding
        // are full-screen first-run flows; hide the tab bar while they are open.
        val onOnboarding = backStackEntry.isFirstRunGate()
        val activity = LocalActivity.current as? MainActivity
        LaunchedEffect(activity) {
            activity?.deeplinkIntents?.collect { intent ->
                navController.handleDeepLink(intent)
            }
        }
        val badgesVm: BottomNavBadgesViewModel = koinViewModel()
        val visasBadge by badgesVm.visasBadge.collectAsStateWithLifecycle()
        val navigationDestinations = bottomTabs.mapIndexed { index, tab ->
            NomadNavigationDestination(
                label = stringResource(tab.label),
                icon = tab.icon,
                badge = if (index == VISAS_PAGE) visasBadge else null,
            )
        }

        // Solid bottom bar, fixed at the bottom edge (DESIGN.md Decisions).
        Scaffold(
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (!onOnboarding) {
                    NomadNavigationBar(
                        destinations = navigationDestinations,
                        selectedIndex = if (onHome) pagerState.currentPage else null,
                        onDestinationClick = { index ->
                            // From a detail screen, collapse back to Home first
                            // (dropping any drill-down); then swipe the pager to
                            // the tapped page.
                            if (!onHome) navController.collapseToHomeShell()
                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                    )
                }
            },
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalStatusThresholds provides warningLeads) {
                    NomadTrackNavHost(
                        navController = navController,
                        contentPadding = innerPadding,
                        pagerState = pagerState,
                        startDestination = startDestination,
                    )
                }
            }
        }
    }
}

internal fun NavHostController.collapseToHomeShell() {
    if (currentDestination?.hasRoute(NomadTrackRoute.Home::class) == true) return
    // Pop back to the existing Home entry: navigating to Home with
    // popUpTo(Home) + launchSingleTop reuses the entry but leaves its lifecycle
    // at CREATED, so the pager pages' collectAsStateWithLifecycle never starts
    // their WhileSubscribed view models and stay on the loading skeleton.
    if (!popBackStack(NomadTrackRoute.Home, inclusive = false)) {
        navigate(NomadTrackRoute.Home) {
            popUpTo(NomadTrackRoute.Home) { inclusive = true }
            launchSingleTop = true
        }
    }
}

internal fun NavBackStackEntry?.isFirstRunGate(): Boolean {
    val destination = this?.destination ?: return false
    return destination.hasRoute(NomadTrackRoute.PermissionOnboarding::class) ||
        destination.hasRoute(NomadTrackRoute.TrackingSetup::class) ||
        (destination.hasRoute(NomadTrackRoute.Restore::class) &&
            toRoute<NomadTrackRoute.Restore>().fromOnboarding)
}
