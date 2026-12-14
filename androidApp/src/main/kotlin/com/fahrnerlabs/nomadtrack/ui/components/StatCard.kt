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
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.isLoud

/**
 * Status-aware count card: title, big value, progress bar, caption. Container
 * tint follows the status level from the shared threshold function.
 * Used by both the 2-column Overview grid and the full-width Stats screen.
 */
@Composable
fun StatCard(
    title: String,
    valueLabel: String,
    ratio: Float,
    status: StatusLevel,
    caption: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val (container, onContainer) = when (status) {
        StatusLevel.DANGER -> MaterialTheme.colorScheme.errorContainer to
            MaterialTheme.colorScheme.onErrorContainer
        StatusLevel.WARNING -> MaterialTheme.colorScheme.tertiaryContainer to
            MaterialTheme.colorScheme.onTertiaryContainer
        StatusLevel.GOOD, StatusLevel.NORMAL ->
            MaterialTheme.colorScheme.surfaceContainerLow to MaterialTheme.colorScheme.onSurface
    }
    val secondaryText = if (status.isLoud) {
        onContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val indicatorColor = when (status) {
        StatusLevel.DANGER -> MaterialTheme.colorScheme.error
        StatusLevel.WARNING -> MaterialTheme.colorScheme.tertiary
        StatusLevel.GOOD, StatusLevel.NORMAL -> MaterialTheme.colorScheme.primary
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
                color = secondaryText,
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
                color = indicatorColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.labelMedium,
                color = secondaryText,
            )
        }
    }
    if (onClick != null) {
        Card(modifier = modifier, onClick = onClick, colors = cardColors) { content() }
    } else {
        Card(modifier = modifier, colors = cardColors) { content() }
    }
}

