package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.TripVisaStatus
import kotlinx.datetime.LocalDate

@Immutable
data class PlannerUiState(
    val isLoading: Boolean = false,
    val trips: List<PlannedTripUi> = emptyList(),
    val loud: TripLoudUi? = null,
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

object PlannerSampleData {
    private val japan = TripRefUi(
        tripId = 1,
        countryCode = "JP",
        countryName = "Japan",
        startDate = LocalDate(2027, 1, 20),
        endDate = LocalDate(2027, 2, 10),
    )
    private val spain = TripRefUi(
        tripId = 2,
        countryCode = "ES",
        countryName = "Spain",
        startDate = LocalDate(2027, 3, 3),
        endDate = LocalDate(2027, 3, 10),
    )
    private val japanCoveredLine = TripLineUi.Visa(
        level = StatusLevel.NORMAL,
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
        projectedDays = 41,
        limit = 90,
        daysLeft = 49,
        daysOver = 0,
    )
    private val spainWarningLine = TripLineUi.Schengen(
        level = StatusLevel.WARNING,
        projectedDays = 85,
        limit = 90,
        daysLeft = 5,
        daysOver = 0,
    )
    private val spainBreachLine = TripLineUi.Schengen(
        level = StatusLevel.DANGER,
        projectedDays = 93,
        limit = 90,
        daysLeft = -3,
        daysOver = 3,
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
        id = spain.tripId,
        countryCode = spain.countryCode,
        countryName = spain.countryName,
        startDate = spain.startDate,
        endDate = spain.endDate,
        lines = listOf(spainCalmLine),
    )
    private val spainWarningTrip = spainCalmTrip.copy(lines = listOf(spainWarningLine))

    val calmState = PlannerUiState(trips = listOf(japanTrip, spainCalmTrip))

    val warningState = PlannerUiState(
        trips = listOf(japanTrip, spainWarningTrip),
        loud = TripLoudUi.SchengenAfterTrips(
            level = StatusLevel.WARNING,
            trip = spain,
            projectedDays = 85,
            limit = 90,
            daysLeft = 5,
            daysOver = 0,
        ),
    )

    val dangerState = PlannerUiState(
        trips = listOf(
            japanTrip.copy(lines = listOf(japanExpiredLine)),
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

    val breachState = PlannerUiState(
        trips = listOf(
            japanTrip,
            spainCalmTrip.copy(lines = listOf(spainBreachLine)),
        ),
        loud = TripLoudUi.SchengenAfterTrips(
            level = StatusLevel.DANGER,
            trip = spain,
            projectedDays = 93,
            limit = 90,
            daysLeft = -3,
            daysOver = 3,
        ),
    )

    val emptyState = PlannerUiState()

    val loadingState = PlannerUiState(isLoading = true)
}
