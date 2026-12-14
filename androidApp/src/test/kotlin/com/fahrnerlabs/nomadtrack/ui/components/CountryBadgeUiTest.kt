package com.fahrnerlabs.nomadtrack.ui.components

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS", application = Application::class)
class CountryBadgeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `flag badge exposes the supplied TalkBack label`() {
        setContent {
            CountryBadge(
                countryCode = "DE",
                size = CountryBadgeDefaults.countryHeaderSize,
                contentDescription = "Germany",
            )
        }

        composeRule.onNodeWithContentDescription("Germany").assertIsDisplayed()
    }

    @Test
    fun `flag badge is decorative when the name sits next to it as text`() {
        setContent {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CountryBadge(countryCode = "DE", size = CountryBadgeDefaults.rowSize)
                Text("Germany")
            }
        }

        composeRule.onNodeWithText("Germany").assertIsDisplayed()
        composeRule.onAllNodes(hasContentDescription("Germany")).fetchSemanticsNodes().let {
            assert(it.isEmpty()) { "expected the flag to be decorative, found ${it.size} description node(s)" }
        }
    }

    @Test
    fun `below 40 dp a known country falls back to the neutral code badge`() {
        setContent { CountryBadge(countryCode = "DE", size = 24.dp) }

        composeRule.onNodeWithText("DE").assertIsDisplayed()
    }

    @Test
    fun `an unknown country code shows the neutral code badge at flag size`() {
        setContent {
            CountryBadge(
                countryCode = "ZZ",
                size = CountryBadgeDefaults.countryHeaderSize,
            )
        }

        composeRule.onNodeWithText("ZZ").assertIsDisplayed()
    }

    @Test
    fun `row size keeps the country name next to a labelled flag`() {
        setContent {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CountryBadge(
                    countryCode = "FR",
                    size = CountryBadgeDefaults.rowSize,
                    contentDescription = "France",
                )
                Text("France")
            }
        }

        composeRule.onNodeWithContentDescription("France").assertIsDisplayed()
        composeRule.onNodeWithText("France").assertIsDisplayed()
    }

    private fun setContent(content: @Composable () -> Unit) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                content()
            }
        }
    }
}
