package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.TripVisaStatus
import com.fahrnerlabs.nomadtrack.viewmodel.PlannedTripInitial
import kotlinx.datetime.LocalDate

@Immutable
data class PlannerUiState(
    val isLoading: Boolean = false,
    val trips: List<PlannedTripUi> = emptyList(),
    val loud: TripLoudUi? = null,
    val noRecordedDays: Boolean = false,
)

@Immutable
data class TripRefUi(
    val tripId: Long,
    val countryCode: String,
    val countryName: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
)

@Immutable
data class PlannedTripUi(
    val id: Long,
    val countryCode: String,
    val countryName: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val lines: List<TripLineUi> = emptyList(),
)

@Immutable
data class TripOverlapUi(
    val otherCountryName: String,
    val otherStartDate: LocalDate,
    val otherEndDate: LocalDate,
    val overlapStart: LocalDate,
    val overlapEnd: LocalDate,
    val overlapDays: Int,
    val thisTripCountsOverlap: Boolean,
    val thisTripStartsLater: Boolean,
    val thisTripDays: Int,
)

@Immutable
sealed interface TripLineUi {
    val level: StatusLevel

    data class Visa(
        override val level: StatusLevel,
        val status: TripVisaStatus,
        val visaId: Long? = null,
        val visaValidUntil: LocalDate? = null,
    ) : TripLineUi

    data class Schengen(
        override val level: StatusLevel,
        val projectedDays: Int,
        val limit: Int,
        val daysLeft: Int,
        val daysOver: Int,
    ) : TripLineUi

    data class Residency(
        override val level: StatusLevel,
        val countryName: String,
        val projectedDays: Int,
        val threshold: Int,
    ) : TripLineUi

    data class Overlap(
        override val level: StatusLevel = StatusLevel.NORMAL,
        val thisCountryName: String,
        val overlap: TripOverlapUi,
    ) : TripLineUi
}

@Immutable
sealed interface TripLoudUi {
    val level: StatusLevel
    val trip: TripRefUi

    data class VisaBeforeTrip(
        override val level: StatusLevel,
        override val trip: TripRefUi,
        val visaId: Long?,
        val visaValidUntil: LocalDate,
        val daysTooLate: Int,
    ) : TripLoudUi

    data class VisaNeeded(
        override val level: StatusLevel,
        override val trip: TripRefUi,
        val daysUntilStart: Int,
    ) : TripLoudUi

    data class SchengenAfterTrips(
        override val level: StatusLevel,
        override val trip: TripRefUi,
        val projectedDays: Int,
        val limit: Int,
        val daysLeft: Int,
        val daysOver: Int,
        val breachDate: LocalDate? = null,
    ) : TripLoudUi

    data class ResidencyLimit(
        override val level: StatusLevel,
        override val trip: TripRefUi,
        val projectedDays: Int,
        val threshold: Int,
        val daysLeft: Int,
        val reached: Boolean,
    ) : TripLoudUi
}

@Immutable
data class TripEditorPreviewUi(
    val draft: Boolean = true,
    val noRecordedDays: Boolean = false,
    val lengthDays: Int? = null,
    val schengen: TripEditorSchengenUi? = null,
    val residency: TripEditorResidencyUi? = null,
    val overlaps: List<TripOverlapUi> = emptyList(),
    val otherNonSchengenTripName: String? = null,
) {
    val hasOverlap: Boolean get() = overlaps.isNotEmpty()
}

@Immutable
data class TripEditorSchengenUi(
    val level: StatusLevel,
    val projectedDays: Int,
    val limit: Int,
    val daysLeft: Int,
    val daysOver: Int,
    val breachDate: LocalDate? = null,
)

@Immutable
data class TripEditorResidencyUi(
    val countryName: String,
    val projectedDays: Int,
    val threshold: Int,
    val taxYearStartYear: Int,
)

object PlannerSampleData {
    private val japan = TripRefUi(
        tripId = 1,
        countryCode = "JP",
        countryName = "Japan",
        startDate = LocalDate(2027, 1, 20),
        endDate = LocalDate(2027, 2, 10),
    )
    private val spainDefault = TripRefUi(
        tripId = 2,
        countryCode = "ES",
        countryName = "Spain",
        startDate = LocalDate(2027, 3, 3),
        endDate = LocalDate(2027, 4, 14),
    )
    private val spainCalm = spainDefault.copy(endDate = LocalDate(2027, 3, 10))
    private val spainOver = spainDefault.copy(endDate = LocalDate(2027, 4, 30))
    private val spainOverlap = spainDefault.copy(
        startDate = LocalDate(2027, 2, 5),
        endDate = LocalDate(2027, 2, 12),
    )

    private val japanCoveredLine = TripLineUi.Visa(
        level = StatusLevel.GOOD,
        status = TripVisaStatus.COVERED,
        visaId = 10,
        visaValidUntil = LocalDate(2027, 7, 4),
    )
    private val japanExpiredLine = TripLineUi.Visa(
        level = StatusLevel.DANGER,
        status = TripVisaStatus.EXPIRES_BEFORE_TRIP,
        visaId = 10,
        visaValidUntil = LocalDate(2027, 1, 4),
    )
    private val spainCalmLine = TripLineUi.Schengen(
        level = StatusLevel.NORMAL,
        projectedDays = 49,
        limit = 90,
        daysLeft = 41,
        daysOver = 0,
    )
    private val spainWarningLine = TripLineUi.Schengen(
        level = StatusLevel.WARNING,
        projectedDays = 84,
        limit = 90,
        daysLeft = 6,
        daysOver = 0,
    )
    private val spainBreachLine = TripLineUi.Schengen(
        level = StatusLevel.DANGER,
        projectedDays = 100,
        limit = 90,
        daysLeft = -10,
        daysOver = 10,
    )

    private val japanOverlap = TripOverlapUi(
        otherCountryName = "Spain",
        otherStartDate = spainOverlap.startDate,
        otherEndDate = spainOverlap.endDate,
        overlapStart = LocalDate(2027, 2, 5),
        overlapEnd = LocalDate(2027, 2, 10),
        overlapDays = 6,
        thisTripCountsOverlap = false,
        thisTripStartsLater = false,
        thisTripDays = 16,
    )
    private val spainOverlapUi = TripOverlapUi(
        otherCountryName = "Japan",
        otherStartDate = japan.startDate,
        otherEndDate = japan.endDate,
        overlapStart = LocalDate(2027, 2, 5),
        overlapEnd = LocalDate(2027, 2, 10),
        overlapDays = 6,
        thisTripCountsOverlap = true,
        thisTripStartsLater = true,
        thisTripDays = 8,
    )

    private val japanTrip = PlannedTripUi(
        id = japan.tripId,
        countryCode = japan.countryCode,
        countryName = japan.countryName,
        startDate = japan.startDate,
        endDate = japan.endDate,
        lines = listOf(japanCoveredLine),
    )
    private val spainCalmTrip = PlannedTripUi(
        id = spainCalm.tripId,
        countryCode = spainCalm.countryCode,
        countryName = spainCalm.countryName,
        startDate = spainCalm.startDate,
        endDate = spainCalm.endDate,
        lines = listOf(spainCalmLine),
    )
    private val spainWarningTrip = PlannedTripUi(
        id = spainDefault.tripId,
        countryCode = spainDefault.countryCode,
        countryName = spainDefault.countryName,
        startDate = spainDefault.startDate,
        endDate = spainDefault.endDate,
        lines = listOf(spainWarningLine),
    )
    private val spainOverTrip = PlannedTripUi(
        id = spainOver.tripId,
        countryCode = spainOver.countryCode,
        countryName = spainOver.countryName,
        startDate = spainOver.startDate,
        endDate = spainOver.endDate,
        lines = listOf(spainBreachLine),
    )

    val calmState = PlannerUiState(trips = listOf(japanTrip, spainCalmTrip))

    val defaultState = PlannerUiState(
        trips = listOf(japanTrip, spainWarningTrip),
        loud = TripLoudUi.SchengenAfterTrips(
            level = StatusLevel.WARNING,
            trip = spainDefault,
            projectedDays = 84,
            limit = 90,
            daysLeft = 6,
            daysOver = 0,
        ),
    )

    val warningState = defaultState

    val dangerState = PlannerUiState(
        trips = listOf(
            japanTrip.copy(startDate = LocalDate(2027, 1, 20), lines = listOf(japanExpiredLine)),
            spainWarningTrip,
        ),
        loud = TripLoudUi.VisaBeforeTrip(
            level = StatusLevel.DANGER,
            trip = japan,
            visaId = 10,
            visaValidUntil = LocalDate(2027, 1, 4),
            daysTooLate = 16,
        ),
    )

    val overState = PlannerUiState(
        trips = listOf(japanTrip, spainOverTrip),
        loud = TripLoudUi.SchengenAfterTrips(
            level = StatusLevel.DANGER,
            trip = spainOver,
            projectedDays = 100,
            limit = 90,
            daysLeft = -10,
            daysOver = 10,
            breachDate = LocalDate(2027, 4, 20),
        ),
    )

    val breachState = overState

    val overlapState = PlannerUiState(
        trips = listOf(
            japanTrip.copy(
                lines = listOf(
                    japanCoveredLine,
                    TripLineUi.Overlap(thisCountryName = japan.countryName, overlap = japanOverlap),
                ),
            ),
            PlannedTripUi(
                id = spainOverlap.tripId,
                countryCode = spainOverlap.countryCode,
                countryName = spainOverlap.countryName,
                startDate = spainOverlap.startDate,
                endDate = spainOverlap.endDate,
                lines = listOf(
                    TripLineUi.Overlap(thisCountryName = spainOverlap.countryName, overlap = spainOverlapUi),
                    spainCalmLine,
                ),
            ),
        ),
    )

    val noDataState = PlannerUiState(
        trips = listOf(
            japanTrip,
            spainCalmTrip.copy(lines = listOf(spainCalmLine.copy(projectedDays = 8, daysLeft = 82))),
        ),
        noRecordedDays = true,
    )

    val emptyState = PlannerUiState()

    val loadingState = PlannerUiState(isLoading = true)
}

object TripEditorSampleData {
    val addInitial = PlannedTripInitial(
        countryCode = "ES",
        startDate = LocalDate(2027, 3, 3),
        endDate = LocalDate(2027, 4, 14),
        status = com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus.TENTATIVE,
        notes = "",
    )

    val okInitial = addInitial.copy(
        startDate = LocalDate(2027, 3, 3),
        endDate = LocalDate(2027, 3, 10),
    )

    val overInitial = addInitial.copy(
        startDate = LocalDate(2027, 3, 3),
        endDate = LocalDate(2027, 4, 30),
    )

    val overlapInitial = addInitial.copy(
        startDate = LocalDate(2027, 2, 5),
        endDate = LocalDate(2027, 2, 12),
    )

    val editInitial = addInitial

    val blankInitial = PlannedTripInitial(
        countryCode = "",
        startDate = null,
        endDate = null,
        status = com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus.TENTATIVE,
        notes = "",
    )

    val defaultPreview = TripEditorPreviewUi(
        draft = false,
        lengthDays = 43,
        schengen = TripEditorSchengenUi(
            level = StatusLevel.WARNING,
            projectedDays = 84,
            limit = 90,
            daysLeft = 6,
            daysOver = 0,
        ),
        residency = TripEditorResidencyUi(
            countryName = "Spain",
            projectedDays = 43,
            threshold = 183,
            taxYearStartYear = 2027,
        ),
        otherNonSchengenTripName = "Japan",
    )

    val okPreview = defaultPreview.copy(
        lengthDays = 8,
        schengen = TripEditorSchengenUi(
            level = StatusLevel.NORMAL,
            projectedDays = 49,
            limit = 90,
            daysLeft = 41,
            daysOver = 0,
        ),
        residency = TripEditorResidencyUi(
            countryName = "Spain",
            projectedDays = 8,
            threshold = 183,
            taxYearStartYear = 2027,
        ),
    )

    val overPreview = defaultPreview.copy(
        lengthDays = 59,
        schengen = TripEditorSchengenUi(
            level = StatusLevel.DANGER,
            projectedDays = 100,
            limit = 90,
            daysLeft = -10,
            daysOver = 10,
            breachDate = LocalDate(2027, 4, 20),
        ),
        residency = TripEditorResidencyUi(
            countryName = "Spain",
            projectedDays = 59,
            threshold = 183,
            taxYearStartYear = 2027,
        ),
    )

    val overlapPreview = okPreview.copy(
        overlaps = listOf(
            TripOverlapUi(
                otherCountryName = "Japan",
                otherStartDate = LocalDate(2027, 1, 20),
                otherEndDate = LocalDate(2027, 2, 10),
                overlapStart = LocalDate(2027, 2, 5),
                overlapEnd = LocalDate(2027, 2, 10),
                overlapDays = 6,
                thisTripCountsOverlap = true,
                thisTripStartsLater = true,
                thisTripDays = 8,
            ),
        ),
    )

    val noDataPreview = TripEditorPreviewUi(
        draft = false,
        noRecordedDays = true,
        lengthDays = 8,
    )

    val draftPreview = TripEditorPreviewUi(draft = true)
}

