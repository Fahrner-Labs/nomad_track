package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

private val SheetTitleStyle = TextStyle(
    fontSize = 20.sp,
    lineHeight = 25.sp,
    fontWeight = FontWeight.Medium,
)

private val CountryRowStyle = TextStyle(
    fontSize = 15.sp,
    lineHeight = 20.sp,
)

/**
 * Modal bottom sheet country picker, restyled to the kit (docs/design/FAH-706/mockup.html
 * `dialog` country / country-empty): handle, title, search field, 56 dp rows with a flag
 * badge and a check on the selected row, and a no-match state. Pass [allowNone] = true to
 * expose a "no country" row (returns `null`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountrySearchSheet(
    currentSelection: String?,
    title: String,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit,
    allowNone: Boolean = false,
    noneLabel: String = stringResource(R.string.comp_country_none_label),
    noneDescription: String? = null,
) {
    val colors = MaterialTheme.nomadColors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.card,
        contentColor = colors.ink,
        tonalElevation = 0.dp,
        dragHandle = null,
    ) {
        CountrySearchSheetContent(
            title = title,
            query = query,
            onQueryChange = { query = it },
            currentSelection = currentSelection,
            onSelect = { code ->
                onSelect(code)
                onDismiss()
            },
            allowNone = allowNone,
            noneLabel = noneLabel,
            noneDescription = noneDescription,
            modifier = Modifier.imePadding(),
        )
    }
}

/** The country search sheet content, without the modal window so goldens can capture it. */
@Composable
@Suppress("LongParameterList")
fun CountrySearchSheetContent(
    title: String,
    query: String,
    onQueryChange: (String) -> Unit,
    currentSelection: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
    allowNone: Boolean = false,
    noneLabel: String = stringResource(R.string.comp_country_none_label),
    noneDescription: String? = null,
) {
    val colors = MaterialTheme.nomadColors
    val filtered = remember(query) {
        val q = query.trim()
        if (q.isEmpty()) {
            CountryCatalog.all
        } else {
            CountryCatalog.all.filter { (code, name) ->
                name.contains(q, ignoreCase = true) || code.startsWith(q, ignoreCase = true)
            }
        }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 320.dp)
            .testTag("country_search_sheet")
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            SheetHandle()
        }
        Text(
            text = title,
            style = SheetTitleStyle,
            color = colors.ink,
        )
        Spacer(Modifier.height(10.dp))
        NomadTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = stringResource(R.string.comp_country_search_placeholder),
            leadingIcon = NomadIcons.Search,
            modifier = Modifier.testTag("country_search_field"),
        )
        Spacer(Modifier.height(8.dp))
        if (filtered.isEmpty()) {
            CountryNoMatches(query = query)
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .selectableGroup(),
                contentPadding = PaddingValues(bottom = 4.dp),
            ) {
                if (allowNone && query.isBlank()) {
                    item(key = "__none__") {
                        NoneRow(
                            label = noneLabel,
                            description = noneDescription,
                            selected = currentSelection == null,
                            onClick = { onSelect(null) },
                            showDivider = filtered.isNotEmpty(),
                        )
                    }
                }
                itemsIndexed(filtered, key = { _, item -> item.first }) { index, (code, name) ->
                    CountryRow(
                        code = code,
                        name = name,
                        selected = currentSelection == code,
                        showDivider = index > 0 || (allowNone && query.isBlank()),
                        onClick = { onSelect(code) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CountryRow(
    code: String,
    name: String,
    selected: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.nomadColors
    Column(modifier = Modifier.fillMaxWidth()) {
        if (showDivider) RowDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CountryBadge(
                countryCode = code,
                size = CountryBadgeDefaults.rowSize,
            )
            Text(
                text = name,
                style = CountryRowStyle.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                NomadIcon(
                    icon = NomadIcons.Check,
                    contentDescription = stringResource(R.string.comp_selected),
                    tint = colors.ink,
                    size = 22.dp,
                )
            }
        }
    }
}

@Composable
private fun NoneRow(
    label: String,
    description: String?,
    selected: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.nomadColors
    Column(modifier = Modifier.fillMaxWidth()) {
        if (showDivider) RowDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconTile(icon = NomadIcons.Flag)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = CountryRowStyle.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = colors.ink,
                )
                description?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                    )
                }
            }
            if (selected) {
                NomadIcon(
                    icon = NomadIcons.Check,
                    contentDescription = stringResource(R.string.comp_selected),
                    tint = colors.ink,
                    size = 22.dp,
                )
            }
        }
    }
}

@Composable
internal fun RowDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.nomadColors.line),
    )
}

@Composable
private fun CountryNoMatches(query: String) {
    val colors = MaterialTheme.nomadColors
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.track),
            contentAlignment = Alignment.Center,
        ) {
            NomadIcon(
                icon = NomadIcons.Search,
                contentDescription = null,
                tint = colors.muted,
                size = 26.dp,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.comp_country_no_matches, query),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.comp_country_no_matches_body),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
            textAlign = TextAlign.Center,
        )
    }
}
