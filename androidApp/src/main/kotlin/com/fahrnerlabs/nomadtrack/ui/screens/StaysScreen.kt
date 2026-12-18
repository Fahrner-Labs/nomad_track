package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.components.AddStaySheet
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.NomadSegmentedField
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeaderLabelledAction
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold
import com.fahrnerlabs.nomadtrack.ui.components.StayFormActions
import com.fahrnerlabs.nomadtrack.ui.components.StayFormState
import com.fahrnerlabs.nomadtrack.ui.components.StayRow
import com.fahrnerlabs.nomadtrack.ui.model.StaysUiState
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import kotlin.time.Instant

private enum class StaysFilter { All, Attention }

@Composable
@Suppress("LongParameterList")
fun StaysScreen(
    state: StaysUiState,
    busy: Boolean,
    onBack: () -> Unit,
    onStayClick: (Long) -> Unit,
    onAddStay: (
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant?,
        notes: String?,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    initialAttention: Boolean = false,
) {
    var showAddSheet by remember { mutableStateOf(false) }
    var filter by remember(initialAttention) {
        mutableStateOf(if (initialAttention) StaysFilter.Attention else StaysFilter.All)
    }
    ScreenScaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.Pushed(
                title = stringResource(R.string.stays_title),
                onNavigationClick = onBack,
                labelledAction = ScreenHeaderLabelledAction(
                    label = stringResource(R.string.stays_add),
                    onClick = { showAddSheet = true },
                    icon = NomadIcons.Plus,
                ),
            )
        },
    ) { innerPadding ->
        when {
            state.isLoading -> StaysLoadingContent(contentPadding = innerPadding)
            state.stays.isEmpty() -> StaysEmptyContent(
                contentPadding = innerPadding,
                onAddStay = { showAddSheet = true },
            )
            else -> StaysContent(
                state = state,
                filter = filter,
                onFilterChange = { filter = it },
                onStayClick = onStayClick,
                contentPadding = innerPadding,
            )
        }
    }

    if (showAddSheet) {
        val currentOpenCountry = state.stays.firstOrNull { it.exitEpochMs == null }?.countryCode
        var addError by remember { mutableStateOf<String?>(null) }
        val saveFailed = stringResource(R.string.stays_save_failed)
        AddStaySheet(
            state = StayFormState(
                busy = busy,
                currentOpenStayCountry = currentOpenCountry,
                excludeDayMillisUtc = state.coveredDayMillisUtc,
                submitError = addError,
            ),
            actions = StayFormActions(
                onCancel = { showAddSheet = false },
                onSubmit = { country, entry, exit, notes ->
                    addError = null
                    onAddStay(country, entry, exit, notes) { result ->
                        if (result.isSuccess) {
                            showAddSheet = false
                        } else {
                            addError = result.exceptionOrNull()?.message ?: saveFailed
                        }
                    }
                },
            ),
        )
    }
}

@Composable
private fun StaysContent(
    state: StaysUiState,
    filter: StaysFilter,
    onFilterChange: (StaysFilter) -> Unit,
    onStayClick: (Long) -> Unit,
    contentPadding: PaddingValues,
) {
    val attentionStays = remember(state.stays, state.weakDaysByStay) {
        state.stays.filter { state.weakDaysByStay.containsKey(it.id) }
    }
    val visible = if (filter == StaysFilter.Attention) attentionStays else state.stays
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("stays_list"),
        contentPadding = contentPadding.plusBottom(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "stays-filter") {
            Box(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp)) {
                NomadSegmentedField(
                    label = null,
                    options = StaysFilter.entries,
                    selected = filter,
                    onSelect = onFilterChange,
                    optionLabel = { option ->
                        when (option) {
                            StaysFilter.All -> stringResource(
                                R.string.stays_filter_all,
                                state.stays.size,
                            )
                            StaysFilter.Attention -> stringResource(
                                R.string.stays_filter_attention,
                                attentionStays.size,
                            )
                        }
                    },
                )
            }
        }
        if (filter == StaysFilter.Attention) {
            if (attentionStays.isEmpty()) {
                item(key = "stays-attention-empty") {
                    StaysAttentionEmptyContent()
                }
            } else {
                item(key = "stays-attention-intro") {
                    Text(
                        text = stringResource(R.string.stays_attention_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.nomadColors.muted,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp),
                    )
                }
            }
        }
        items(visible, key = { it.id }) { stay ->
            Box(modifier = Modifier.padding(horizontal = 20.dp).animateItem()) {
                StayRow(
                    stay = stay,
                    weakDays = state.weakDaysByStay[stay.id],
                    showWeakDays = filter == StaysFilter.Attention,
                    onClick = { onStayClick(stay.id) },
                )
            }
        }
    }
}

@Composable
private fun StaysEmptyContent(
    contentPadding: PaddingValues,
    onAddStay: () -> Unit,
) {
    StaysEmptyFrame(contentPadding = contentPadding) {
        EmptyTile(icon = NomadIcons.MapPin)
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.stays_empty_title),
            style = KitTitleStyle,
            color = MaterialTheme.nomadColors.ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.stays_empty_caption),
            style = KitBodyStyle,
            color = MaterialTheme.nomadColors.muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        NomadButton(
            text = stringResource(R.string.stays_add),
            onClick = onAddStay,
            leadingIcon = {
                NomadIcon(icon = NomadIcons.Plus, contentDescription = null, size = 18.dp)
            },
            modifier = Modifier.testTag("stays_empty_add"),
        )
    }
}

@Composable
private fun StaysAttentionEmptyContent() {
    val colors = MaterialTheme.nomadColors
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.goodTint),
            contentAlignment = Alignment.Center,
        ) {
            NomadIcon(
                icon = NomadIcons.CircleCheckBig,
                contentDescription = null,
                tint = colors.good,
                size = 26.dp,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.stays_attention_empty_title),
            style = KitTitleStyle,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.stays_attention_empty_body),
            style = KitBodyStyle,
            color = colors.muted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun StaysEmptyFrame(
    contentPadding: PaddingValues,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 32.dp)
            .padding(top = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}

@Composable
private fun EmptyTile(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    val colors = MaterialTheme.nomadColors
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.track),
        contentAlignment = Alignment.Center,
    ) {
        NomadIcon(
            icon = icon,
            contentDescription = null,
            tint = colors.muted,
            size = 26.dp,
        )
    }
}

@Composable
private fun StaysLoadingContent(contentPadding: PaddingValues) {
    val loadingLabel = stringResource(R.string.comp_loading)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .testTag("stays_loading")
            .semantics(mergeDescendants = true) { contentDescription = loadingLabel },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(4) { StaysSkeletonCard() }
    }
}

@Composable
private fun StaysSkeletonCard() {
    val colors = MaterialTheme.nomadColors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.line),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.track),
            )
            Column(modifier = Modifier.weight(1f)) {
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.65f), height = 12)
                Spacer(Modifier.height(8.dp))
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.85f), height = 10)
            }
        }
    }
}
