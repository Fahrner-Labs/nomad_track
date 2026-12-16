package com.fahrnerlabs.nomadtrack

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.navigation.NomadTrackRoute
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.NomadNavigationBar
import com.fahrnerlabs.nomadtrack.ui.model.NomadNavigationDestination
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class NomadTrackAppBottomBarTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val destinations = listOf(
        NomadNavigationDestination(label = "Today", icon = NomadIcons.House),
        NomadNavigationDestination(label = "Trips", icon = NomadIcons.Luggage),
        NomadNavigationDestination(label = "Visas", icon = NomadIcons.IdCard),
    )

    private fun setApp(startDestination: Any) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                Scaffold(
                    bottomBar = {
                        if (!backStackEntry.isFirstRunGate()) {
                            NomadNavigationBar(
                                destinations = destinations,
                                selectedIndex = null,
                                onDestinationClick = {},
                            )
                        }
                    },
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                        modifier = Modifier.padding(innerPadding),
                    ) {
                        composable<NomadTrackRoute.Home> {
                            NavButton("Settings") { navController.navigate(NomadTrackRoute.Settings) }
                        }
                        composable<NomadTrackRoute.Settings> {
                            NavButton("Restore") { navController.navigate(NomadTrackRoute.Restore()) }
                        }
                        composable<NomadTrackRoute.PermissionOnboarding> {
                            NavButton("Restore from onboarding") {
                                navController.navigate(NomadTrackRoute.Restore(fromOnboarding = true))
                            }
                        }
                        composable<NomadTrackRoute.Restore> {
                            Text("Restore screen")
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun NavButton(label: String, onClick: () -> Unit) {
        Column {
            Button(onClick = onClick) { Text(label) }
        }
    }

    private fun tabBarShown(): Boolean =
        composeRule.onAllNodesWithTag("nav_item_0").fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `restore entered from onboarding hides the main tab bar`() {
        setApp(NomadTrackRoute.PermissionOnboarding)
        assertTrue("onboarding itself has no tab bar", !tabBarShown())

        composeRule.onNodeWithText("Restore from onboarding").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Restore screen").assertExists()
        assertTrue("restore from onboarding must stay inside the first-run gate", !tabBarShown())
    }

    @Test
    fun `restore entered from Settings keeps the main tab bar`() {
        setApp(NomadTrackRoute.Home)
        assertTrue("Home shows the main tab bar", tabBarShown())

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Restore").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Restore screen").assertExists()
        assertTrue("restore from Settings keeps the main tab bar", tabBarShown())
    }
}
