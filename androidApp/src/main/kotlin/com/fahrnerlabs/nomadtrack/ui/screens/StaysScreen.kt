package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import com.fahrnerlabs.nomadtrack.ui.components.rememberSkeletonGraceExpired
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.components.AddStaySheet
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeaderLabelledAction
import com.fahrnerlabs.nomadtrack.ui.components.StayFormActions
import com.fahrnerlabs.nomadtrack.ui.components.StayFormState
import com.fahrnerlabs.nomadtrack.ui.components.EmptyState
import com.fahrnerlabs.nomadtrack.ui.components.SkeletonList
import com.fahrnerlabs.nomadtrack.ui.components.ListPhase
import com.fahrnerlabs.nomadtrack.ui.components.listPhase
import androidx.compose.animation.Crossfade
import com.fahrnerlabs.nomadtrack.ui.components.StayRow
import com.fahrnerlabs.nomadtrack.ui.model.StaysUiState
import kotlin.time.Instant
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons

@Composable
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
) {
    var showAddSheet by remember { mutableStateOf(false) }
    ScreenScaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.Pushed(
                title = stringResource(R.string.stays_title),
                onNavigationClick = onBack,
                subtitle = if (state.stays.isEmpty()) {
                    null
                } else {
                    pluralStringResource(R.plurals.stays_recorded, state.stays.size, state.stays.size)
                },
                labelledAction = ScreenHeaderLabelledAction(
                    label = stringResource(R.string.stays_add),
                    onClick = { showAddSheet = true },
                    icon = NomadIcons.Plus,
                ),
            )
        },
    ) { innerPadding ->
        val graceExpired = rememberSkeletonGraceExpired()
        Crossfade(
            targetState = listPhase(state.stays.isNotEmpty(), graceExpired),
            label = "stays-content",
        ) { phase ->
            when (phase) {
                ListPhase.LOADING -> SkeletonList(contentPadding = innerPadding)
                ListPhase.EMPTY -> EmptyState(
                    icon = NomadIcons.Map,
                    title = stringResource(R.string.stays_empty_title),
                    caption = stringResource(R.string.stays_empty_caption),
                    contentPadding = innerPadding,
                    actionLabel = stringResource(R.string.stays_add),
                    onAction = { showAddSheet = true },
                )
                ListPhase.CONTENT -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = innerPadding.plusBottom(24.dp),
                ) {
                    items(state.stays, key = { it.id }) { stay ->
                        Column(Modifier.animateItem()) {
                            StayRow(
                                stay = stay,
                                modifier = Modifier
                                    .clickable { onStayClick(stay.id) }
                                    .padding(horizontal = 16.dp),
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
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
