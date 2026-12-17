package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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

/** Bottom-sheet wrapper around the shared [StayForm] for creating a stay. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStaySheet(
    state: StayFormState,
    actions: StayFormActions,
) {
    val colors = MaterialTheme.nomadColors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = actions.onCancel,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.card,
        contentColor = colors.ink,
        tonalElevation = 0.dp,
        dragHandle = null,
    ) {
        AddStaySheetContent(
            state = state,
            actions = actions,
            modifier = Modifier.imePadding(),
        )
    }
}

/** The Add stay form sheet content, without the modal window so goldens can capture it. */
@Composable
fun AddStaySheetContent(
    state: StayFormState,
    actions: StayFormActions,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("add_stay_sheet")
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            SheetHandle()
        }
        Text(
            text = stringResource(R.string.comp_add_stay_title),
            style = SheetTitleStyle,
            color = colors.ink,
        )
        Spacer(Modifier.height(14.dp))
        StayForm(
            state = state,
            actions = actions,
            stackedActions = true,
        )
    }
}
