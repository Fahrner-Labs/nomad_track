package com.fahrnerlabs.nomadtrack

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation.NavHostController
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
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var navController: NavHostController

    private val destinations = listOf(
        NomadNavigationDestination(label = "Today", icon = NomadIcons.House),
        NomadNavigationDestination(label = "Trips", icon = NomadIcons.Luggage),
        NomadNavigationDestination(label = "Visas", icon = NomadIcons.IdCard),
    )

    private fun setApp(startDestination: NomadTrackRoute = NomadTrackRoute.Home) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                val controller = rememberNavController()
                navController = controller
                val backStackEntry by controller.currentBackStackEntryAsState()
                Scaffold(
                    bottomBar = {
                        if (backStackEntry.showsMainTabBar()) {
                            NomadNavigationBar(
                                destinations = destinations,
                                selectedIndex = null,
                                onDestinationClick = {},
                            )
                        }
                    },
                ) { innerPadding ->
                    NavHost(
                        navController = controller,
                        startDestination = startDestination,
                        modifier = Modifier.padding(innerPadding),
                    ) {
                        composable<NomadTrackRoute.Home> { Text("Home") }
                        composable<NomadTrackRoute.Stays> { Text("Stays") }
                        composable<NomadTrackRoute.Stats> { Text("Stats") }
                        composable<NomadTrackRoute.Settings> { Text("Settings") }
                        composable<NomadTrackRoute.Rules> { Text("Rules") }
                        composable<NomadTrackRoute.AppLock> { Text("AppLock") }
                        composable<NomadTrackRoute.BackupAndExport> { Text("BackupAndExport") }
                        composable<NomadTrackRoute.RemindersAndWarnings> { Text("Reminders") }
                        composable<NomadTrackRoute.PermissionOnboarding> { Text("Onboarding") }
                        composable<NomadTrackRoute.TrackingSetup> { Text("TrackingSetup") }
                        composable<NomadTrackRoute.Restore> { Text("Restore") }
                        composable<NomadTrackRoute.Diagnostics> { Text("Diagnostics") }
                        composable<NomadTrackRoute.TrackingHealth> { Text("TrackingHealth") }
                        composable<NomadTrackRoute.VisaDetail> { Text("VisaDetail") }
                        composable<NomadTrackRoute.VisaEditor> { Text("VisaEditor") }
                        composable<NomadTrackRoute.StayDetail> { Text("StayDetail") }
                        composable<NomadTrackRoute.CountryDetail> { Text("CountryDetail") }
                        composable<NomadTrackRoute.ShareReceiver> { Text("ShareReceiver") }
                        composable<NomadTrackRoute.Profile> { Text("Profile") }
                        composable<NomadTrackRoute.PersonalDocumentDetail> { Text("PersonalDocumentDetail") }
                        composable<NomadTrackRoute.PersonalDocumentEditor> { Text("PersonalDocumentEditor") }
                        composable<NomadTrackRoute.PlannedTripEditor> { Text("PlannedTripEditor") }
                        composable<NomadTrackRoute.About> { Text("About") }
                    }
                }
            }
        }
    }

    private fun tabBarShown(): Boolean =
        composeRule.onAllNodesWithTag("nav_item_0").fetchSemanticsNodes().isNotEmpty()

    private fun pressSystemBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }

    private fun assertPushedScreenHidesTabBar(route: NomadTrackRoute, label: String) {
        setApp()
        composeRule.waitForIdle()
        assertTrue("Home shows the main tab bar", tabBarShown())

        composeRule.runOnIdle { navController.navigate(route) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(label).assertIsDisplayed()
        assertTrue("$label must hide the main tab bar", !tabBarShown())

        pressSystemBack()
        composeRule.onNodeWithText("Home").assertIsDisplayed()
        assertTrue("going back to Home restores the main tab bar", tabBarShown())
    }

    @Test
    fun `home keeps the main tab bar`() {
        setApp()
        composeRule.waitForIdle()
        assertTrue("Home shows the main tab bar", tabBarShown())
    }

    @Test
    fun `planned trip editor add hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.PlannedTripEditor(), "PlannedTripEditor")

    @Test
    fun `planned trip editor edit hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.PlannedTripEditor(tripId = 7), "PlannedTripEditor")

    @Test
    fun `settings hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.Settings, "Settings")

    @Test
    fun `stays hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.Stays(), "Stays")

    @Test
    fun `stats hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.Stats, "Stats")

    @Test
    fun `country detail hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.CountryDetail("DE"), "CountryDetail")

    @Test
    fun `stay detail hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.StayDetail(1), "StayDetail")

    @Test
    fun `visa detail hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.VisaDetail(1), "VisaDetail")

    @Test
    fun `visa editor add hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.VisaEditor(), "VisaEditor")

    @Test
    fun `visa editor edit hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.VisaEditor(visaId = 1), "VisaEditor")

    @Test
    fun `personal document detail hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.PersonalDocumentDetail(1), "PersonalDocumentDetail")

    @Test
    fun `personal document editor hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.PersonalDocumentEditor(), "PersonalDocumentEditor")

    @Test
    fun `profile hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.Profile, "Profile")

    @Test
    fun `rules hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.Rules, "Rules")

    @Test
    fun `app lock hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.AppLock, "AppLock")

    @Test
    fun `backup and export hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.BackupAndExport, "BackupAndExport")

    @Test
    fun `reminders and warnings hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.RemindersAndWarnings, "Reminders")

    @Test
    fun `tracking health hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.TrackingHealth, "TrackingHealth")

    @Test
    fun `diagnostics hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.Diagnostics, "Diagnostics")

    @Test
    fun `about and legal hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.About, "About")

    @Test
    fun `share receiver hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.ShareReceiver, "ShareReceiver")

    @Test
    fun `onboarding hides the main tab bar`() {
        setApp(NomadTrackRoute.PermissionOnboarding)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Onboarding").assertIsDisplayed()
        assertTrue("onboarding has no tab bar", !tabBarShown())
    }

    @Test
    fun `tracking setup hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.TrackingSetup(), "TrackingSetup")

    @Test
    fun `restore hides the main tab bar`() =
        assertPushedScreenHidesTabBar(NomadTrackRoute.Restore(), "Restore")

    @Test
    fun `restore entered from onboarding hides the main tab bar`() {
        setApp(NomadTrackRoute.PermissionOnboarding)
        composeRule.waitForIdle()
        assertTrue("onboarding itself has no tab bar", !tabBarShown())

        composeRule.runOnIdle { navController.navigate(NomadTrackRoute.Restore(fromOnboarding = true)) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Restore").assertIsDisplayed()
        assertTrue("restore from onboarding must stay outside the tab bar", !tabBarShown())
    }

    @Test
    fun `restore reached through settings hides the main tab bar`() {
        setApp()
        composeRule.waitForIdle()
        composeRule.runOnIdle {
            navController.navigate(NomadTrackRoute.Settings)
            navController.navigate(NomadTrackRoute.Restore())
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Restore").assertIsDisplayed()
        assertTrue("restore from Settings hides the tab bar", !tabBarShown())

        pressSystemBack()
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        assertTrue("Settings keeps the tab bar hidden", !tabBarShown())

        pressSystemBack()
        composeRule.onNodeWithText("Home").assertIsDisplayed()
        assertTrue("Home restores the tab bar", tabBarShown())
    }
}
