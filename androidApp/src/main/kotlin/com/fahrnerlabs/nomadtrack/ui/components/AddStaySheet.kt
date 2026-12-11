package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.comp_add_stay_title
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.time.Instant

/** Bottom-sheet wrapper around the shared [StayForm] for creating a stay. */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongParameterList")
// TODO(FAH-613): remove this suppression
@Composable
fun AddStaySheet(
    busy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant?,
        notes: String?,
    ) -> Unit,
    initialCountryCode: String? = null,
    initialEntryAt: Instant? = null,
    initialExitAt: Instant? = null,
    currentOpenStayCountry: String? = null,
    excludeDayMillisUtc: Set<Long> = emptySet(),
    submitError: String? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 360.dp)
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                text = stringResource(Res.string.comp_add_stay_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            StayForm(
                busy = busy,
                onCancel = onDismiss,
                onSubmit = onSubmit,
                initialCountryCode = initialCountryCode,
                initialEntryAt = initialEntryAt,
                initialExitAt = initialExitAt,
                currentOpenStayCountry = currentOpenStayCountry,
                excludeDayMillisUtc = excludeDayMillisUtc,
                submitError = submitError,
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}
