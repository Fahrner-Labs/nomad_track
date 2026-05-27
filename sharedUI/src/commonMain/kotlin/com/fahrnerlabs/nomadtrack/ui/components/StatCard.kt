package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Threshold-aware count card: title, big value, progress bar, caption. Container
 * tint shifts to tertiaryContainer at ratio ≥ 0.8 and errorContainer at ≥ 0.95
 * so the card draws the eye when the user is approaching/exceeding a limit.
 * Used by both the 2-column Overview grid and the full-width Stats screen.
 */
@Composable
fun StatCard(
    title: String,
    valueLabel: String,
    ratio: Float,
    caption: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val (container, onContainer) = when {
        ratio >= STAT_CARD_CRITICAL -> MaterialTheme.colorScheme.errorContainer to
            MaterialTheme.colorScheme.onErrorContainer
        ratio >= STAT_CARD_WARNING -> MaterialTheme.colorScheme.tertiaryContainer to
            MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.surface to MaterialTheme.colorScheme.onSurface
    }
    val cardColors = CardDefaults.cardColors(
        containerColor = container,
        contentColor = onContainer,
    )
    val content: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = onContainer.copy(alpha = 0.75f),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.labelMedium,
                color = onContainer.copy(alpha = 0.75f),
            )
        }
    }
    if (onClick != null) {
        Card(modifier = modifier, onClick = onClick, colors = cardColors) { content() }
    } else {
        Card(modifier = modifier, colors = cardColors) { content() }
    }
}

private const val STAT_CARD_WARNING = 0.8f
private const val STAT_CARD_CRITICAL = 0.95f
