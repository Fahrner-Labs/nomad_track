package com.fahrnerlabs.nomadtrack

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material3.Badge
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.activity.compose.LocalActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.navigation.HOME_PAGE_COUNT
import com.fahrnerlabs.nomadtrack.navigation.NomadTrackNavHost
import com.fahrnerlabs.nomadtrack.navigation.NomadTrackRoute
import com.fahrnerlabs.nomadtrack.navigation.VISAS_PAGE
import com.fahrnerlabs.nomadtrack.ui.theme.LocalStatusThresholds
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.viewmodel.BottomNavBadgesViewModel
import androidx.compose.ui.res.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlinx.coroutines.launch

private data class BottomTab(
    @StringRes val label: Int,
    val icon: ImageVector,
)

// Order matches the Home pager pages (OVERVIEW_PAGE / PLANNER_PAGE / VISAS_PAGE).
// Profile and Settings live in the account avatar (see AccountAvatarAction), so
// the bar stays at three swipeable destinations.
private val bottomTabs = listOf(
    BottomTab(R.string.shell_tab_today, Icons.Filled.Home),
    BottomTab(R.string.shell_tab_trips, Icons.Filled.Luggage),
    BottomTab(R.string.shell_tab_visas, Icons.Filled.CardMembership),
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
        // The permission wizard is a full-screen first-run gate; it owns its own
        // bottom navigation (dots + Continue), so hide the tab bar there.
        val onOnboarding =
            currentDestination?.hasRoute(NomadTrackRoute.PermissionOnboarding::class) == true
        val activity = LocalActivity.current as? MainActivity
        LaunchedEffect(activity) {
            activity?.deeplinkIntents?.collect { intent ->
                navController.handleDeepLink(intent)
            }
        }
        val badgesVm: BottomNavBadgesViewModel = koinViewModel()
        val expiringSoon by badgesVm.visasExpiringSoon.collectAsStateWithLifecycle()

        // Solid bottom bar, fixed at the bottom edge (DESIGN.md Decisions).
        Scaffold(
            bottomBar = {
                if (!onOnboarding) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.nomadColors.line)
                        NavigationBar(
                            containerColor = MaterialTheme.nomadColors.bottomBar,
                            tonalElevation = 0.dp,
                        ) {
                            bottomTabs.forEachIndexed { index, tab ->
                                val selected = onHome && pagerState.currentPage == index
                                val badgeCount = if (index == VISAS_PAGE) expiringSoon else 0
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        // From a detail screen, collapse back to Home first
                                        // (dropping any drill-down); then swipe the pager to
                                        // the tapped page.
                                        if (!onHome) {
                                            navController.navigate(NomadTrackRoute.Home) {
                                                popUpTo(NomadTrackRoute.Home)
                                                launchSingleTop = true
                                            }
                                        }
                                        scope.launch { pagerState.animateScrollToPage(index) }
                                    },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (badgeCount > 0) {
                                                    Badge { Text(badgeCount.toString()) }
                                                }
                                            },
                                        ) {
                                            Icon(tab.icon, contentDescription = null)
                                        }
                                    },
                                    label = { Text(stringResource(tab.label)) },
                                )
                            }
                        }
                    }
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
