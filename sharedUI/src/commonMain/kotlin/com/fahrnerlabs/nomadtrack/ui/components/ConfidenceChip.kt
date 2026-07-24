package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence

/**
 * The one confidence badge (review §4.5). Previously three implementations
 * disagreed on labels — the same value read "High" on the stays list and
 * "Strong" on the detail screen. Canonical labels now match the enum.
 */
@Composable
fun ConfidenceChip(band: StayConfidence, modifier: Modifier = Modifier) {
    val colors = band.bandColors()
    LabelChip(
        text = band.bandLabel(),
        container = colors.container,
        content = colors.onContainer,
        modifier = modifier,
    )
}

/** Container/on-container pair for a confidence band; also feeds the day heatmap. */
data class BandColors(val container: Color, val onContainer: Color)

@Composable
fun StayConfidence.bandColors(): BandColors = when (this) {
    StayConfidence.VERIFIED -> BandColors(
        container = MaterialTheme.colorScheme.tertiaryContainer,
        onContainer = MaterialTheme.colorScheme.onTertiaryContainer,
    )
    StayConfidence.HIGH -> BandColors(
        container = MaterialTheme.colorScheme.primaryContainer,
        onContainer = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    StayConfidence.MEDIUM -> BandColors(
        container = MaterialTheme.colorScheme.surfaceVariant,
        onContainer = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    StayConfidence.LOW -> BandColors(
        container = MaterialTheme.colorScheme.errorContainer,
        onContainer = MaterialTheme.colorScheme.onErrorContainer,
    )
}

fun StayConfidence.bandLabel(): String = when (this) {
    StayConfidence.VERIFIED -> "Verified"
    StayConfidence.HIGH -> "High"
    StayConfidence.MEDIUM -> "Medium"
    StayConfidence.LOW -> "Low"
}

/** Low-level pill: small label on a tinted container. */
@Composable
fun LabelChip(
    text: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(6.dp),
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = content,
        modifier = modifier
            .clip(shape)
            .background(container)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}
