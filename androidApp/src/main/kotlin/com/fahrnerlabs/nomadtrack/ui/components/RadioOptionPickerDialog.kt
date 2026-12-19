package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

/**
 * Single-choice picker for "what kind of evidence is this?" after the user attaches a file.
 * Renders the kit options sheet (docs/design/FAH-706/mockup.html `dialog` option): the
 * initial selection carries the check, and tapping a row confirms it immediately (the
 * callers clear their pending state, which closes the sheet). [onDismiss] handles a
 * scrim tap or system back.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T : Any> RadioOptionPickerDialog(
    title: String,
    options: List<T>,
    initialSelection: T,
    labelOf: @Composable (T) -> String,
    onDismiss: () -> Unit,
    onConfirm: (T) -> Unit,
) {
    val colors = MaterialTheme.nomadColors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.card,
        contentColor = colors.ink,
        tonalElevation = 0.dp,
        dragHandle = null,
    ) {
        OptionsSheetContent(
            title = title,
            options = options,
            selected = initialSelection,
            labelOf = labelOf,
            onSelect = { option ->
                onConfirm(option)
            },
        )
    }
}
