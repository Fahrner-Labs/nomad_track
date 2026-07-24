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
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.Icons
import com.fahrnerlabs.nomadtrack.ui.components.rememberSkeletonGraceExpired
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.components.AddStaySheet
import com.fahrnerlabs.nomadtrack.ui.components.EmptyState
import com.fahrnerlabs.nomadtrack.ui.components.SkeletonList
import com.fahrnerlabs.nomadtrack.ui.components.StayRow
import com.fahrnerlabs.nomadtrack.ui.model.StaysUiState
import kotlinx.coroutines.delay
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
                        Text("All stays")
                        if (state.stays.isNotEmpty()) {
                            Text(
                                text = "${state.stays.size} recorded",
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
                Icon(imageVector = Icons.Filled.Add, contentDescription = "Add stay")
            }
            }
        },
    ) { innerPadding ->
        val skeletonGracePeriod = !rememberSkeletonGraceExpired()
        if (state.stays.isEmpty()) {
            if (skeletonGracePeriod) {
                SkeletonList(contentPadding = innerPadding)
            } else {
                EmptyState(
                    icon = Icons.Outlined.Map,
                    title = "No stays yet",
                    caption = "Enable tracking from Settings and your country stays will appear here.",
                    contentPadding = innerPadding.plusBottom(contentPadding.calculateBottomPadding() + 88.dp),
                )
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding.plusBottom(contentPadding.calculateBottomPadding() + 88.dp),
        ) {
            items(state.stays, key = { it.id }) { stay ->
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

    if (showAddSheet) {
        val currentOpenCountry = state.stays.firstOrNull { it.exitEpochMs == null }?.countryCode
        var addError by remember { mutableStateOf<String?>(null) }
        AddStaySheet(
            busy = busy,
            onDismiss = { showAddSheet = false },
            onSubmit = { country, entry, exit, notes ->
                addError = null
                onAddStay(country, entry, exit, notes) { result ->
                    if (result.isSuccess) {
                        showAddSheet = false
                    } else {
                        addError = result.exceptionOrNull()?.message ?: "Couldn't save the stay."
                    }
                }
            },
            currentOpenStayCountry = currentOpenCountry,
            excludeDayMillisUtc = state.coveredDayMillisUtc,
            submitError = addError,
        )
    }
}
