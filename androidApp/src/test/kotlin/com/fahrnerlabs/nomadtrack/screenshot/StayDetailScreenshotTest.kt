@file:Suppress("MaxLineLength")

package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.evidence.StayDetailActions
import com.fahrnerlabs.nomadtrack.evidence.StayDetailContent
import com.fahrnerlabs.nomadtrack.evidence.StayEditContent
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.viewmodel.StayDetailState
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import java.util.Locale
import java.util.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.time.Instant

private val stayDetailStay = CountryStay(
    id = 7,
    countryCode = "PT",
    entryAt = Instant.parse("2026-12-03T12:00:00Z"),
    exitAt = Instant.parse("2026-12-15T12:00:00Z"),
    entryLat = null,
    entryLng = null,
    exitLat = null,
    exitLng = null,
    confidence = StayConfidence.HIGH,
    notes = "Hotel near the river",
)

private val stayDetailEvidence = listOf(
    Evidence(
        id = 1,
        type = EvidenceType.LODGING,
        filePath = "stay-evidence/hotel-booking.pdf",
        createdAt = Instant.parse("2026-12-04T10:00:00Z"),
    ),
)

private fun stayDetailTestState(stateName: String): StayDetailState {
    val confidence = if (stateName == "low") StayConfidence.LOW else StayConfidence.HIGH
    val notes = if (stateName == "default") "Hotel near the river" else null
    val evidence = if (stateName == "default") stayDetailEvidence else emptyList()
    val stay = stayDetailStay.copy(confidence = confidence, notes = notes)
    return StayDetailState(
        stay = stay,
        evidence = evidence,
        derivedConfidence = confidence,
    )
}

@Composable
private fun stayDetailScreenContent(stateName: String) {
    StayDetailContent(
        state = stayDetailTestState(stateName),
        busy = false,
        actions = StayDetailActions(),
        fileFor = { File(it.filePath) },
        citizenships = setOf("PT"),
    )
}

private fun ComposeContentTestRule.captureStayDetailGolden(
    fileName: String,
    darkTheme: Boolean,
    fontScale: Float,
    stateName: String,
) {
    setContent {
        val baseDensity = LocalDensity.current
        NomadTrackTheme(darkTheme = darkTheme) {
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale),
            ) {
                stayDetailScreenContent(stateName)
            }
        }
    }
    waitForIdle()
    onRoot().captureRoboImage("$fileName.png")
}

private fun ComposeContentTestRule.captureStayEditGolden(
    fileName: String,
    darkTheme: Boolean,
    fontScale: Float,
) {
    setContent {
        val baseDensity = LocalDensity.current
        NomadTrackTheme(darkTheme = darkTheme) {
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale),
            ) {
                StayEditContent(
                    stay = stayDetailStay,
                    busy = false,
                    submitError = null,
                    onClose = {},
                    onSave = { _, _, _, _ -> },
                )
            }
        }
    }
    waitForIdle()
    onRoot().captureRoboImage("$fileName.png")
}

private fun pinStayDetailLocale(locale: Locale): Pair<TimeZone, Locale> {
    val previousZone = TimeZone.getDefault()
    val previousLocale = Locale.getDefault()
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    Locale.setDefault(locale)
    return previousZone to previousLocale
}

private fun restoreStayDetailLocale(previous: Pair<TimeZone, Locale>) {
    TimeZone.setDefault(previous.first)
    Locale.setDefault(previous.second)
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class StayDetailScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previous: Pair<TimeZone, Locale>

    @Before
    fun pin() {
        previous = pinStayDetailLocale(Locale.US)
    }

    @After
    fun restore() {
        restoreStayDetailLocale(previous)
    }

    @Test
    fun StayDetailDefaultEnDefaultLight() = composeRule.captureStayDetailGolden("stay_detail_default_en_default_light", false, 1.0f, "default")

    @Test
    fun StayDetailDefaultEnDefaultDark() = composeRule.captureStayDetailGolden("stay_detail_default_en_default_dark", true, 1.0f, "default")

    @Test
    fun StayDetailDefaultEnLargeLight() = composeRule.captureStayDetailGolden("stay_detail_default_en_large_light", false, 2.0f, "default")

    @Test
    fun StayDetailDefaultEnLargeDark() = composeRule.captureStayDetailGolden("stay_detail_default_en_large_dark", true, 2.0f, "default")

    @Test
    fun StayDetailNoAttachmentsEnDefaultLight() = composeRule.captureStayDetailGolden("stay_detail_no_attachments_en_default_light", false, 1.0f, "no_attachments")

    @Test
    fun StayDetailNoAttachmentsEnDefaultDark() = composeRule.captureStayDetailGolden("stay_detail_no_attachments_en_default_dark", true, 1.0f, "no_attachments")

    @Test
    fun StayDetailNoAttachmentsEnLargeLight() = composeRule.captureStayDetailGolden("stay_detail_no_attachments_en_large_light", false, 2.0f, "no_attachments")

    @Test
    fun StayDetailNoAttachmentsEnLargeDark() = composeRule.captureStayDetailGolden("stay_detail_no_attachments_en_large_dark", true, 2.0f, "no_attachments")

    @Test
    fun StayDetailLowEnDefaultLight() = composeRule.captureStayDetailGolden("stay_detail_low_en_default_light", false, 1.0f, "low")

    @Test
    fun StayDetailLowEnDefaultDark() = composeRule.captureStayDetailGolden("stay_detail_low_en_default_dark", true, 1.0f, "low")

    @Test
    fun StayDetailLowEnLargeLight() = composeRule.captureStayDetailGolden("stay_detail_low_en_large_light", false, 2.0f, "low")

    @Test
    fun StayDetailLowEnLargeDark() = composeRule.captureStayDetailGolden("stay_detail_low_en_large_dark", true, 2.0f, "low")

    @Test
    fun StayEditEnDefaultLight() = composeRule.captureStayEditGolden("stay_edit_en_default_light", false, 1.0f)

    @Test
    fun StayEditEnDefaultDark() = composeRule.captureStayEditGolden("stay_edit_en_default_dark", true, 1.0f)

    @Test
    fun StayEditEnLargeLight() = composeRule.captureStayEditGolden("stay_edit_en_large_light", false, 2.0f)

    @Test
    fun StayEditEnLargeDark() = composeRule.captureStayEditGolden("stay_edit_en_large_dark", true, 2.0f)
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "de-rDE-w411dp-h891dp-420dpi", application = Application::class)
class StayDetailScreenshotDeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previous: Pair<TimeZone, Locale>

    @Before
    fun pin() {
        previous = pinStayDetailLocale(Locale.GERMANY)
    }

    @After
    fun restore() {
        restoreStayDetailLocale(previous)
    }

    @Test
    fun StayDetailDefaultDeDefaultLight() = composeRule.captureStayDetailGolden("stay_detail_default_de_default_light", false, 1.0f, "default")

    @Test
    fun StayDetailDefaultDeDefaultDark() = composeRule.captureStayDetailGolden("stay_detail_default_de_default_dark", true, 1.0f, "default")

    @Test
    fun StayDetailDefaultDeLargeLight() = composeRule.captureStayDetailGolden("stay_detail_default_de_large_light", false, 2.0f, "default")

    @Test
    fun StayDetailDefaultDeLargeDark() = composeRule.captureStayDetailGolden("stay_detail_default_de_large_dark", true, 2.0f, "default")

    @Test
    fun StayDetailNoAttachmentsDeDefaultLight() = composeRule.captureStayDetailGolden("stay_detail_no_attachments_de_default_light", false, 1.0f, "no_attachments")

    @Test
    fun StayDetailNoAttachmentsDeDefaultDark() = composeRule.captureStayDetailGolden("stay_detail_no_attachments_de_default_dark", true, 1.0f, "no_attachments")

    @Test
    fun StayDetailNoAttachmentsDeLargeLight() = composeRule.captureStayDetailGolden("stay_detail_no_attachments_de_large_light", false, 2.0f, "no_attachments")

    @Test
    fun StayDetailNoAttachmentsDeLargeDark() = composeRule.captureStayDetailGolden("stay_detail_no_attachments_de_large_dark", true, 2.0f, "no_attachments")

    @Test
    fun StayDetailLowDeDefaultLight() = composeRule.captureStayDetailGolden("stay_detail_low_de_default_light", false, 1.0f, "low")

    @Test
    fun StayDetailLowDeDefaultDark() = composeRule.captureStayDetailGolden("stay_detail_low_de_default_dark", true, 1.0f, "low")

    @Test
    fun StayDetailLowDeLargeLight() = composeRule.captureStayDetailGolden("stay_detail_low_de_large_light", false, 2.0f, "low")

    @Test
    fun StayDetailLowDeLargeDark() = composeRule.captureStayDetailGolden("stay_detail_low_de_large_dark", true, 2.0f, "low")

    @Test
    fun StayEditDeDefaultLight() = composeRule.captureStayEditGolden("stay_edit_de_default_light", false, 1.0f)

    @Test
    fun StayEditDeDefaultDark() = composeRule.captureStayEditGolden("stay_edit_de_default_dark", true, 1.0f)

    @Test
    fun StayEditDeLargeLight() = composeRule.captureStayEditGolden("stay_edit_de_large_light", false, 2.0f)

    @Test
    fun StayEditDeLargeDark() = composeRule.captureStayEditGolden("stay_edit_de_large_dark", true, 2.0f)
}
