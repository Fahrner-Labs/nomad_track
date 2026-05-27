package com.fahrnerlabs.nomadtrack.navigation

import kotlinx.serialization.Serializable

sealed interface NomadTrackRoute {
    @Serializable
    data object Overview : NomadTrackRoute

    @Serializable
    data object Stays : NomadTrackRoute

    @Serializable
    data object Stats : NomadTrackRoute

    @Serializable
    data object Settings : NomadTrackRoute

    @Serializable
    data object PermissionOnboarding : NomadTrackRoute

    @Serializable
    data object Diagnostics : NomadTrackRoute

    @Serializable
    data object Visas : NomadTrackRoute

    @Serializable
    data class StayDetail(val stayId: Long) : NomadTrackRoute
}
