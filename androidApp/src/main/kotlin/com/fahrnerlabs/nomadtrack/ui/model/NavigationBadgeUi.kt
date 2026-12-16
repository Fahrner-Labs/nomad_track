package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

enum class NavigationBadgeLevel { Warning, Danger }

@Immutable
data class NavigationBadgeUi(
    val count: Int,
    val level: NavigationBadgeLevel,
)

@Immutable
data class NomadNavigationDestination(
    val label: String,
    val icon: ImageVector,
    val badge: NavigationBadgeUi? = null,
)
