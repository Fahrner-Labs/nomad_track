package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

private val SheetTitleStyle = TextStyle(
    fontSize = 20.sp,
    lineHeight = 25.sp,
    fontWeight = FontWeight.Medium,
)

private val OptionRowStyle = TextStyle(
    fontSize = 15.sp,
    lineHeight = 20.sp,
)

/**
 * The kit single-choice sheet (docs/design/FAH-706/mockup.html `dialog` option): handle,
 * 20 sp title and 56 dp rows with a check on the selected row. Tapping a row selects and
 * dismisses.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> OptionsBottomSheet(
    title: String,
    options: List<T>,
    selected: T,
    labelOf: @Composable (T) -> String,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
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
            selected = selected,
            labelOf = labelOf,
            onSelect = { option ->
                onSelect(option)
                onDismiss()
            },
        )
    }
}

/** The options sheet content, without the modal window so goldens and tests can capture it. */
@Composable
fun <T> OptionsSheetContent(
    title: String,
    options: List<T>,
    selected: T?,
    labelOf: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("options_sheet")
            .padding(horizontal = 20.dp)
            .padding(bottom = 12.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            SheetHandle()
        }
        Text(
            text = title,
            style = SheetTitleStyle,
            color = colors.ink,
        )
        Spacer(Modifier.height(4.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .selectableGroup(),
        ) {
            options.forEachIndexed { index, option ->
                if (index > 0) RowDivider()
                val isSelected = option == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .selectable(
                            selected = isSelected,
                            onClick = { onSelect(option) },
                            role = Role.RadioButton,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = labelOf(option),
                        style = OptionRowStyle.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSelected) {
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
    }
}
