package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.pluralStringResource
import com.fahrnerlabs.nomadtrack.ui.resources.stays_title
import com.fahrnerlabs.nomadtrack.ui.resources.stays_save_failed
import com.fahrnerlabs.nomadtrack.ui.resources.stays_recorded
import com.fahrnerlabs.nomadtrack.ui.resources.stays_empty_title
import com.fahrnerlabs.nomadtrack.ui.resources.stays_empty_caption
import com.fahrnerlabs.nomadtrack.ui.resources.stays_add
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.Icons
import com.fahrnerlabs.nomadtrack.ui.components.rememberSkeletonGraceExpired
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.components.AddStaySheet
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaysScreen(
    state: StaysUiState,
    busy: Boolean,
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
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var showAddSheet by remember { mutableStateOf(false) }
    Scaffold(
        // Frost underlap (brief batch 7): pad only the top; the list draws
    // beneath the translucent nav bar and pads its own bottom instead.
        modifier = modifier
            .padding(top = contentPadding.calculateTopPadding())
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(stringResource(Res.string.stays_title))
                        if (state.stays.isNotEmpty()) {
                            Text(
                                text = pluralStringResource(Res.plurals.stays_recorded, state.stays.size, state.stays.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            Box(modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding())) {
            FloatingActionButton(onClick = { showAddSheet = true }) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = stringResource(Res.string.stays_add))
            }
            }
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
                    icon = Icons.Outlined.Map,
                    title = stringResource(Res.string.stays_empty_title),
                    caption = stringResource(Res.string.stays_empty_caption),
                    contentPadding = innerPadding.plusBottom(contentPadding.calculateBottomPadding() + 88.dp),
                )
                ListPhase.CONTENT -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = innerPadding.plusBottom(contentPadding.calculateBottomPadding() + 88.dp),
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
        val saveFailed = stringResource(Res.string.stays_save_failed)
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
