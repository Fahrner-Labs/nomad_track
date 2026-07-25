package com.fahrnerlabs.nomadtrack

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.HazeMaterials
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.navigation.NomadTrackNavHost
import com.fahrnerlabs.nomadtrack.navigation.NomadTrackRoute
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.ui.viewmodel.BottomNavBadgesViewModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.shell_tab_profile
import com.fahrnerlabs.nomadtrack.ui.resources.shell_tab_settings
import com.fahrnerlabs.nomadtrack.ui.resources.shell_tab_stays
import com.fahrnerlabs.nomadtrack.ui.resources.shell_tab_today
import com.fahrnerlabs.nomadtrack.ui.resources.shell_tab_visas
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.reflect.KClass

private data class BottomTab(
    val label: StringResource,
    val icon: ImageVector,
    val route: NomadTrackRoute,
    val routeClass: KClass<out NomadTrackRoute>,
)

private val bottomTabs = listOf(
    BottomTab(
        Res.string.shell_tab_today,
        Icons.Filled.Home,
        NomadTrackRoute.Overview,
        NomadTrackRoute.Overview::class,
    ),
    BottomTab(
        Res.string.shell_tab_stays,
        Icons.AutoMirrored.Filled.List,
        NomadTrackRoute.Stays,
        NomadTrackRoute.Stays::class,
    ),
    BottomTab(
        Res.string.shell_tab_visas,
        Icons.Filled.CardMembership,
        NomadTrackRoute.Visas,
        NomadTrackRoute.Visas::class,
    ),
    BottomTab(
        Res.string.shell_tab_profile,
        Icons.Filled.Person,
        NomadTrackRoute.Profile,
        NomadTrackRoute.Profile::class,
    ),
    BottomTab(
        Res.string.shell_tab_settings,
        Icons.Filled.Settings,
        NomadTrackRoute.Settings,
        NomadTrackRoute.Settings::class,
    ),
)

@Composable
fun NomadTrackApp() {
    NomadTrackTheme {
        val userPrefs = koinInject<UserPreferences>()
        val onboardingCompleted by userPrefs.onboardingCompleted.collectAsStateWithLifecycle()
        // First-launch gate: fresh installs (and devices where app data was
        // cleared) land on PermissionOnboarding; everyone else goes straight
        // to Today. The StateFlow seeds synchronously from SharedPreferences
        // so we don't flash an empty Today before redirecting.
        val startDestination: NomadTrackRoute = if (onboardingCompleted) {
            NomadTrackRoute.Overview
        } else {
            NomadTrackRoute.PermissionOnboarding
        }
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = backStackEntry?.destination
        val activity = LocalContext.current as? MainActivity
        LaunchedEffect(activity) {
            activity?.deeplinkIntents?.collect { intent ->
                navController.handleDeepLink(intent)
            }
        }
        val badgesVm: BottomNavBadgesViewModel = koinViewModel()
        val expiringSoon by badgesVm.visasExpiringSoon.collectAsStateWithLifecycle()

        // Frosted chrome (design brief batch 7): the nav bar is transparent
        // and blurs whatever the tab screens scroll beneath it. Top bars are
        // deliberately NOT frosted — Scaffold lays screen content out below
        // them, so there is nothing behind a top bar to blur; restructuring
        // every screen for a top-bar underlap wasn't worth it.
        val hazeState = remember { HazeState() }
        Scaffold(
            bottomBar = {
                NavigationBar(
                    containerColor = Color.Transparent,
                    modifier = Modifier.hazeEffect(hazeState, HazeMaterials.ultraThin()),
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentDestination.matches(tab.routeClass)
                        val badgeCount = if (tab.route is NomadTrackRoute.Visas) expiringSoon else 0
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(tab.route) {
                                        // Each tab tap collapses any sub-screens (e.g. StayDetail
                                        // drill-downs) back to a clean top-of-tab. Deliberately
                                        // NOT using saveState/restoreState — those preserve each
                                        // tab's drill-down and surprise users by re-opening a
                                        // child screen when they tap the parent tab.
                                        popUpTo(NomadTrackRoute.Overview)
                                        launchSingleTop = true
                                    }
                                }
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
            },
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
                NomadTrackNavHost(
                    navController = navController,
                    contentPadding = innerPadding,
                    startDestination = startDestination,
                )
            }
        }
    }
}

private fun NavDestination?.matches(routeClass: KClass<out NomadTrackRoute>): Boolean =
    this?.hierarchy?.any { it.hasRoute(routeClass) } == true
