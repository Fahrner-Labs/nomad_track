package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/**
 * True once the skeleton grace period has elapsed (review §4.14). List screens
 * show [SkeletonList] while an empty list might still just be the DB's first
 * emission; only after this flips do they show a real empty state — otherwise
 * users see a false "No X yet" flash on slow loads.
 */
@Composable
fun rememberSkeletonGraceExpired(): Boolean {
    var expired by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SKELETON_GRACE_MS)
        expired = true
    }
    return expired
}

const val SKELETON_GRACE_MS = 180L
