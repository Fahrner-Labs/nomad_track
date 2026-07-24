package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * The screen-top hero card (review §4.6) — flag/emoji lead, weighted center
 * column, right-aligned trailing column — previously hand-rolled by five
 * screens (stay, visa, country, personal-document detail + Overview's
 * current-stay card). Colors default to the primary container; detail screens
 * with urgency states pass error/tertiary containers instead.
 */
@Composable
fun HeroCard(
    leading: @Composable () -> Unit,
    center: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) { center() }
            trailing?.let {
                Spacer(Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End) { it() }
            }
        }
    }
}

/** The trailing "big number over caption" stat most hero cards end with. */
@Composable
fun HeroStat(value: String, label: String) {
    Text(
        text = value,
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.SemiBold,
    )
    Text(text = label, style = MaterialTheme.typography.labelMedium)
}
