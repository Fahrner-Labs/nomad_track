package com.fahrnerlabs.nomadtrack.ui.model

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Scenarios the debug build can seed into the local database. Not present in release builds. */
enum class DebugScenario(val key: String) {
    INSIDE_SCHENGEN_WARNING("inside-schengen-warning"),
    INSIDE_SCHENGEN_DANGER("inside-schengen-danger"),
    OUTSIDE_VISA_ON_ARRIVAL("outside-visa-on-arrival"),
    ALL_CLEAR("all-clear"),
    LITTLE_DATA("little-data"),
    EMPTY("empty"),
    FORECAST_SHOWN("forecast-shown"),
    FORECAST_NOT_APPLICABLE("forecast-not-applicable"),
    FORECAST_TOO_FEW_RECORDED_DAYS("forecast-too-few-recorded-days"),
    FORECAST_NO_CURRENT_STAY("forecast-no-current-stay"),
    FORECAST_OUTSIDE_AREA("forecast-outside-area"),
    FORECAST_LIMIT_ALREADY_REACHED("forecast-limit-already-reached"),
    FORECAST_NOT_WITHIN_HORIZON("forecast-not-within-horizon"),
    DOCUMENTS_ALL_LEVELS("documents-all-levels"),
    PLANNED_TRIP_VISA_CONFLICT("planned-trip-visa-conflict"),
    ;

    companion object {
        fun fromKey(key: String): DebugScenario? = entries.firstOrNull { it.key == key.trim().lowercase() }
    }
}

data class ScenarioFixture(
    val stays: List<CountryStay> = emptyList(),
    val visas: List<Visa> = emptyList(),
    val documents: List<PersonalDocument> = emptyList(),
    val plannedTrips: List<PlannedTrip> = emptyList(),
)

/**
 * Fixture data for every debug scenario. Uses [OverviewSampleData.now] as the fixed "today",
 * like the Roborazzi goldens, so counts and forecast dates never drift.
 */
object ScenarioSampleData {
    val now: Instant = OverviewSampleData.now
    val today: LocalDate = now.toLocalDateTime(TimeZone.UTC).date

    fun fixture(scenario: DebugScenario): ScenarioFixture = when (scenario) {
        DebugScenario.INSIDE_SCHENGEN_WARNING -> ScenarioFixture(
            stays = listOf(openStay(1, "DE", -77)),
        )

        DebugScenario.INSIDE_SCHENGEN_DANGER -> ScenarioFixture(
            stays = listOf(openStay(1, "DE", -85)),
        )

        DebugScenario.OUTSIDE_VISA_ON_ARRIVAL -> ScenarioFixture(
            stays = listOf(
                closedStay(1, "DE", -55, -30),
                openStay(2, "TH", -24),
            ),
            visas = listOf(
                visa(
                    id = 1,
                    country = "TH",
                    type = VisaType.NO_VISA_REQUIRED,
                    validFromDay = -60,
                    validUntilDay = 300,
                    maxStayDays = 30,
                ),
            ),
        )

        DebugScenario.ALL_CLEAR -> ScenarioFixture(
            stays = listOf(openStay(1, "DE", -20)),
            documents = listOf(document(1, PersonalDocumentType.PASSPORT, "US", 900)),
        )

        DebugScenario.LITTLE_DATA,
        DebugScenario.FORECAST_TOO_FEW_RECORDED_DAYS,
        -> ScenarioFixture(
            stays = listOf(openStay(1, "DE", -8)),
            documents = listOf(document(1, PersonalDocumentType.PASSPORT, "US", 900)),
        )

        DebugScenario.EMPTY -> ScenarioFixture()

        DebugScenario.FORECAST_SHOWN -> ScenarioFixture(
            stays = listOf(
                closedStay(1, "DE", -170, -155),
                openStay(2, "FR", -61),
            ),
        )

        DebugScenario.FORECAST_NOT_APPLICABLE -> ScenarioFixture(
            stays = listOf(openStay(1, "DE", -20)),
            documents = listOf(document(1, PersonalDocumentType.PASSPORT, "DE", 900)),
        )

        DebugScenario.FORECAST_NO_CURRENT_STAY -> ScenarioFixture(
            stays = listOf(closedStay(1, "DE", -40, -20)),
        )

        DebugScenario.FORECAST_OUTSIDE_AREA -> ScenarioFixture(
            stays = listOf(
                closedStay(1, "DE", -55, -30),
                openStay(2, "TH", -19),
            ),
        )

        DebugScenario.FORECAST_LIMIT_ALREADY_REACHED -> ScenarioFixture(
            stays = listOf(openStay(1, "DE", -89)),
        )

        DebugScenario.FORECAST_NOT_WITHIN_HORIZON -> ScenarioFixture(
            stays = listOf(
                closedStay(1, "MA", -40, -26),
                openStay(2, "DE", -12),
            ),
        )

        DebugScenario.DOCUMENTS_ALL_LEVELS -> documentsAllLevels()

        DebugScenario.PLANNED_TRIP_VISA_CONFLICT -> plannedTripVisaConflict()
    }

    private fun documentsAllLevels(): ScenarioFixture {
        val documents = listOf(
            document(1, PersonalDocumentType.PASSPORT, "US", 900),
            document(2, PersonalDocumentType.PASSPORT, "US", 120),
            document(3, PersonalDocumentType.PASSPORT, "US", 30),
            document(4, PersonalDocumentType.PASSPORT, "US", -10),
            document(5, PersonalDocumentType.RESIDENCE_PERMIT, "PT", 200),
            document(6, PersonalDocumentType.RESIDENCE_PERMIT, "PT", 60),
            document(7, PersonalDocumentType.RESIDENCE_PERMIT, "PT", 20),
            document(8, PersonalDocumentType.RESIDENCE_PERMIT, "PT", -10),
            document(9, PersonalDocumentType.ID_CARD, "US", 500),
            document(10, PersonalDocumentType.DRIVERS_LICENSE, "US", 60),
            document(11, PersonalDocumentType.OTHER, "US", 10),
            document(12, PersonalDocumentType.ID_CARD, "US", -10),
        )
        val visas = listOf(
            stayPermissionVisa(1, "TH", 300),
            stayPermissionVisa(2, "TH", 60),
            stayPermissionVisa(3, "JP", 20),
            stayPermissionVisa(4, "JP", -10),
        )
        return ScenarioFixture(
            stays = listOf(openStay(1, "DE", -20)),
            visas = visas,
            documents = documents,
        )
    }

    private fun plannedTripVisaConflict(): ScenarioFixture = ScenarioFixture(
        stays = listOf(openStay(1, "DE", -72)),
        visas = listOf(
            visa(
                id = 1,
                country = "JP",
                type = VisaType.TOURIST,
                validFromDay = -30,
                validUntilDay = 10,
                maxStayDays = 90,
            ),
            visa(
                id = 2,
                country = "FR",
                type = VisaType.TOURIST,
                scope = VisaScope.SCHENGEN,
                validFromDay = -30,
                validUntilDay = 180,
            ),
        ),
        plannedTrips = listOf(
            plannedTrip(1, "ES", startDay = 10, endDay = 21),
            plannedTrip(2, "JP", startDay = 30, endDay = 40),
        ),
    )

    private fun openStay(id: Long, country: String, entryDay: Int): CountryStay =
        stay(id, country, entryDay, exitDay = null)

    private fun closedStay(id: Long, country: String, entryDay: Int, exitDay: Int): CountryStay =
        stay(id, country, entryDay, exitDay)

    private fun stay(
        id: Long,
        country: String,
        entryDay: Int,
        exitDay: Int?,
    ): CountryStay = CountryStay(
        id = id,
        countryCode = country,
        entryAt = noonUtc(entryDay),
        exitAt = exitDay?.let(::noonUtc),
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.HIGH,
        notes = null,
        source = StaySource.AUTO,
    )

    private fun visa(
        id: Long,
        country: String,
        type: VisaType,
        validFromDay: Int,
        validUntilDay: Int,
        scope: VisaScope = VisaScope.SINGLE,
        maxStayDays: Int? = null,
    ): Visa = Visa(
        id = id,
        countryCode = country,
        type = type,
        scope = scope,
        documentNumber = null,
        issuedAt = null,
        validFrom = startOfDayUtc(validFromDay),
        validUntil = startOfDayUtc(validUntilDay),
        maxStayDays = maxStayDays,
        multiEntry = true,
        notes = null,
        createdAt = now,
    )

    private fun stayPermissionVisa(id: Long, country: String, validUntilDay: Int): Visa =
        visa(
            id = id,
            country = country,
            type = VisaType.TOURIST,
            validFromDay = -60,
            validUntilDay = validUntilDay,
            maxStayDays = 30,
        )

    private fun document(
        id: Long,
        type: PersonalDocumentType,
        country: String,
        validUntilDay: Int,
    ): PersonalDocument = PersonalDocument(
        id = id,
        type = type,
        countryCode = country,
        documentNumber = null,
        fullName = "Debug Scenario",
        nationality = null,
        issuedAt = startOfDayUtc(-1000),
        validUntil = startOfDayUtc(validUntilDay),
        notes = null,
        createdAt = now,
    )

    private fun plannedTrip(id: Long, country: String, startDay: Int, endDay: Int): PlannedTrip =
        PlannedTrip(
            id = id,
            countryCode = country,
            startDate = today.plus(startDay, DateTimeUnit.DAY),
            endDate = today.plus(endDay, DateTimeUnit.DAY),
            status = PlannedTripStatus.BOOKED,
            notes = null,
            createdAt = now,
        )

    private fun noonUtc(dayOffset: Int): Instant =
        LocalDateTime(dayOn(dayOffset), LocalTime(12, 0)).toInstant(TimeZone.UTC)

    private fun startOfDayUtc(dayOffset: Int): Instant =
        dayOn(dayOffset).atStartOfDayIn(TimeZone.UTC)

    private fun dayOn(dayOffset: Int): LocalDate = today.plus(dayOffset, DateTimeUnit.DAY)
}
