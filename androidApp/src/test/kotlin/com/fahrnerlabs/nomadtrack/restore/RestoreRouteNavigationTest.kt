package com.fahrnerlabs.nomadtrack.restore

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.navigation.NomadTrackRoute
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class RestoreRouteNavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var navController: NavHostController

    private fun setContent(startDestination: Any) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                val controller = rememberNavController()
                navController = controller
                NavHost(navController = controller, startDestination = startDestination) {
                    composable<NomadTrackRoute.Home> { Text("Home") }
                    composable<NomadTrackRoute.Settings> { Text("Settings") }
                    composable<NomadTrackRoute.PermissionOnboarding> { Text("Onboarding") }
                    composable<NomadTrackRoute.Restore> { Text("Restore") }
                }
            }
        }
    }

    @Test
    fun `leaving a Settings restore rebuilds Home with a fresh entry`() {
        setContent(NomadTrackRoute.Home)
        composeRule.waitForIdle()
        var oldHomeId = ""
        composeRule.runOnIdle {
            oldHomeId = navController.currentBackStackEntry!!.id
            navController.navigate(NomadTrackRoute.Settings)
            navController.navigate(NomadTrackRoute.Restore())
        }
        composeRule.waitForIdle()

        composeRule.runOnIdle { navController.navigateToToday() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.runOnIdle {
            val home = navController.currentBackStackEntry!!
            assertTrue(home.destination.hasRoute(NomadTrackRoute.Home::class))
            assertNotEquals(oldHomeId, home.id)
            assertNull("Restore and Settings must be popped", navController.previousBackStackEntry)
        }
    }

    @Test
    fun `leaving an onboarding restore lands on a fresh Home with nothing beneath it`() {
        setContent(NomadTrackRoute.PermissionOnboarding)
        composeRule.waitForIdle()
        composeRule.runOnIdle {
            navController.navigate(NomadTrackRoute.Restore(fromOnboarding = true))
        }
        composeRule.waitForIdle()

        composeRule.runOnIdle { navController.navigateToToday() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.runOnIdle {
            val home = navController.currentBackStackEntry!!
            assertTrue(home.destination.hasRoute(NomadTrackRoute.Home::class))
            assertNull(
                "Onboarding and Restore must be popped",
                navController.previousBackStackEntry,
            )
            assertTrue(
                "the restored app is not mid-transition",
                home.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED),
            )
        }
    }
}
