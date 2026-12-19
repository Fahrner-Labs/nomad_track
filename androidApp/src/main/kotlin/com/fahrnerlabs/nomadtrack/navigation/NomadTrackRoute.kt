package com.fahrnerlabs.nomadtrack.navigation

import kotlinx.serialization.Serializable

sealed interface NomadTrackRoute {
    /** Swipeable shell hosting the Overview / Planner / Visas pager pages. */
    @Serializable
    data object Home : NomadTrackRoute

    @Serializable
    data object Overview : NomadTrackRoute

    @Serializable
    data class Stays(val attention: Boolean = false) : NomadTrackRoute

    @Serializable
    data object Stats : NomadTrackRoute

    @Serializable
    data object Settings : NomadTrackRoute

    @Serializable
    data object Rules : NomadTrackRoute

    @Serializable
    data object AppLock : NomadTrackRoute

    @Serializable
    data object BackupAndExport : NomadTrackRoute

    @Serializable
    data object RemindersAndWarnings : NomadTrackRoute

    @Serializable
    data object PermissionOnboarding : NomadTrackRoute

    @Serializable
    data class TrackingSetup(val startAtBattery: Boolean = false) : NomadTrackRoute

    @Serializable
    data class Restore(val fromOnboarding: Boolean = false) : NomadTrackRoute

    @Serializable
    data object Diagnostics : NomadTrackRoute

    @Serializable
    data object TrackingHealth : NomadTrackRoute

    @Serializable
    data object Visas : NomadTrackRoute

    @Serializable
    data class VisaDetail(val visaId: Long) : NomadTrackRoute

    @Serializable
    data class VisaEditor(
        val visaId: Long? = null,
        val initialCountryCode: String? = null,
    ) : NomadTrackRoute

    @Serializable
    data class StayDetail(val stayId: Long) : NomadTrackRoute

    @Serializable
    data class CountryDetail(val countryCode: String) : NomadTrackRoute

    @Serializable
    data object ShareReceiver : NomadTrackRoute

    @Serializable
    data object Profile : NomadTrackRoute

    @Serializable
    data class PersonalDocumentDetail(val documentId: Long) : NomadTrackRoute

    @Serializable
    data class PersonalDocumentEditor(val documentId: Long? = null) : NomadTrackRoute

    @Serializable
    data object Planner : NomadTrackRoute

    @Serializable
    data class PlannedTripEditor(val tripId: Long? = null) : NomadTrackRoute

    @Serializable
    data object About : NomadTrackRoute
}
