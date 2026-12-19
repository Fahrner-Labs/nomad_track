package com.fahrnerlabs.nomadtrack

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.navigation.HOME_PAGE_COUNT
import com.fahrnerlabs.nomadtrack.navigation.OVERVIEW_PAGE
import com.fahrnerlabs.nomadtrack.navigation.PLANNER_PAGE
import com.fahrnerlabs.nomadtrack.navigation.VISAS_PAGE
import com.fahrnerlabs.nomadtrack.navigation.NomadTrackRoute
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.NomadNavigationBar
import com.fahrnerlabs.nomadtrack.ui.model.NomadNavigationDestination
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.ui.viewmodel.SUBSCRIPTION_TIMEOUT_MS
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class HomeTabNavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

    class TabPageViewModel : ViewModel() {
        val state = flow { emit("loaded") }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = "loading",
        )
    }

    @Composable
    private fun TabPage(name: String, navController: NavHostController) {
        val viewModel: TabPageViewModel = viewModel(key = name)
        val state by viewModel.state.collectAsStateWithLifecycle()
        Column {
            Text("$name:$state")
            Button(onClick = { navController.navigate(NomadTrackRoute.Settings) }) {
                Text("open settings")
            }
        }
    }

    private fun setApp() {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val onHome = backStackEntry?.destination?.hasRoute(NomadTrackRoute.Home::class) == true
                val pagerState = rememberPagerState(pageCount = { HOME_PAGE_COUNT })
                val scope = rememberCoroutineScope()
                val destinations = listOf(
                    NomadNavigationDestination(label = "Today", icon = NomadIcons.House),
                    NomadNavigationDestination(label = "Trips", icon = NomadIcons.Luggage),
                    NomadNavigationDestination(label = "Visas", icon = NomadIcons.IdCard),
                )
                Scaffold(
                    bottomBar = {
                        NomadNavigationBar(
                            destinations = destinations,
                            selectedIndex = if (onHome) pagerState.currentPage else null,
                            onDestinationClick = { index ->
                                if (!onHome) navController.collapseToHomeShell()
                                scope.launch { pagerState.animateScrollToPage(index) }
                            },
                        )
                    },
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = NomadTrackRoute.Home,
                        modifier = Modifier.padding(innerPadding),
                    ) {
                        composable<NomadTrackRoute.Home> {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize(),
                                key = { page -> page },
                            ) { page ->
                                when (page) {
                                    OVERVIEW_PAGE -> TabPage("today", navController)
                                    PLANNER_PAGE -> TabPage("trips", navController)
                                    VISAS_PAGE -> TabPage("visas", navController)
                                }
                            }
                        }
                        composable<NomadTrackRoute.Settings> {
                            Text("Settings screen")
                        }
                    }
                }
            }
        }
    }

    private fun assertTabLoadsAfterPushedScreen(tabIndex: Int, page: String) {
        setApp()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("today:loaded").assertExists()

        composeRule.onNodeWithText("open settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Settings screen").assertExists()

        composeRule.onNodeWithTag("nav_item_$tabIndex").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 2_000) {
            composeRule.onAllNodesWithText("$page:loaded").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("$page:loaded").assertExists()
    }

    @Test
    fun `trips tab loads after switching from a pushed screen`() {
        assertTabLoadsAfterPushedScreen(PLANNER_PAGE, "trips")
    }

    @Test
    fun `visas tab loads after switching from a pushed screen`() {
        assertTabLoadsAfterPushedScreen(VISAS_PAGE, "visas")
    }
}
