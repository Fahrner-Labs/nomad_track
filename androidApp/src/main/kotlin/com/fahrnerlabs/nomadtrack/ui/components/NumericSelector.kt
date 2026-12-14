package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Product-neutral numeric selector, variant A (the ruler), as a fixed bottom
 * sheet. The field owns min, max and step; plus/minus, typing, the hardware
 * keyboard and screen-reader actions are always available alongside the ruler.
 */
@Suppress("LongParameterList")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NumericSelector(
    label: String,
    unit: String,
    min: Double,
    max: Double,
    step: Double,
    value: Double,
    defaultValue: Double,
    onConfirm: (Double) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    tuning: NumericSelectorTuning = NumericSelectorTuning.Default,
) {
    val spec = remember(label, unit, min, max, step, defaultValue) {
        NumericSelectorSpec(label, unit, min, max, step, defaultValue)
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = sheetState,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
        dragHandle = null,
    ) {
        NumericSelectorContent(
            spec = spec,
            initialValue = value,
            onConfirm = onConfirm,
            onCancel = onCancel,
            modifier = Modifier.imePadding(),
            tuning = tuning,
        )
    }
}

/**
 * Plain, previewable sheet content: takes immutable spec/value and callbacks.
 * The uncommitted edit lives here until Done confirms it; Cancel discards it.
 */
@Composable
fun NumericSelectorContent(
    spec: NumericSelectorSpec,
    initialValue: Double,
    onConfirm: (Double) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    tuning: NumericSelectorTuning = NumericSelectorTuning.Default,
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val mode = spec.mode(tuning)
    val editor = remember(spec, initialValue, tuning, haptic) {
        NumericSelectorEditor(spec, initialValue, haptic, tuning)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onPreviewKeyEvent(editor::handleNavigationKey)
            .padding(top = 10.dp, bottom = 16.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            GrabHandle()
            Spacer(Modifier.height(10.dp))
            SheetHeader(label = spec.label, onCancel = onCancel)
            Spacer(Modifier.height(6.dp))
            ValueRow(
                spec = spec,
                ui = ValueFieldUi(
                    fieldValue = editor.fieldValue,
                    focused = editor.fieldFocused,
                    displayedValue = editor.draft.value,
                ),
                onFieldValueChange = editor::onFieldValueChange,
                onFocusChanged = editor::onFieldFocusChanged,
                onDoneIme = {
                    editor.commitTextField()
                    focusManager.clearFocus()
                },
                onKey = { event ->
                    val handled = editor.handleFieldKey(event)
                    if (handled) focusManager.clearFocus()
                    handled
                },
            )
            WasRow(
                spec = spec,
                originalValue = editor.draft.originalValue,
                onReset = { editor.update(editor.draft.reset()) },
                onDefault = { editor.update(editor.draft.restoreDefault()) },
            )
        }
        when (mode) {
            NumericSelectorMode.Ruler -> RulerControl(
                spec = spec,
                value = editor.draft.value,
                visualValue = editor.visualValue.toDouble(),
                tuning = tuning,
                callbacks = RulerCallbacks(
                    onDragBy = { delta -> editor.dragBy(delta) },
                    onDragVisual = editor::dragTo,
                    onSetValue = { raw -> editor.update(editor.draft.set(raw)) },
                    onAdjust = { direction, multiplier ->
                        editor.update(editor.draft.adjust(direction, multiplier))
                    },
                    incLabel = stringResource(R.string.comp_numeric_increase, spec.formatNumber(spec.step)),
                    decLabel = stringResource(R.string.comp_numeric_decrease, spec.formatNumber(spec.step)),
                ),
            )
            NumericSelectorMode.QuickPicks -> Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                QuickPicks(
                    spec = spec,
                    oldValue = editor.draft.originalValue,
                    selected = editor.draft.value,
                    onPick = { pick -> editor.update(editor.draft.set(pick)) },
                )
            }
            NumericSelectorMode.PlusMinus -> Unit
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            PlusMinusRow(
                spec = spec,
                mode = mode,
                tuning = tuning,
                onAdjust = { direction, multiplier ->
                    editor.update(editor.draft.adjust(direction, multiplier))
                },
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val confirmed = editor.commitTextField()
                    focusManager.clearFocus()
                    onConfirm(confirmed)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(stringResource(R.string.comp_numeric_done), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private class NumericSelectorEditor(
    val spec: NumericSelectorSpec,
    initialValue: Double,
    private val haptic: HapticFeedback,
    tuning: NumericSelectorTuning,
) {
    private val throttle = HapticTickThrottle(tuning.hapticMinGapMs)

    var draft by mutableStateOf(NumericSelectorDraft.open(spec, initialValue))
        private set
    var visualValue by mutableStateOf(draft.value.toFloat())
        private set
    var fieldValue by mutableStateOf(TextFieldValue(spec.formatNumber(draft.value)))
    var fieldFocused by mutableStateOf(false)
        private set

    fun onFieldValueChange(value: TextFieldValue) {
        fieldValue = value
    }

    fun onFieldFocusChanged(focused: Boolean) {
        if (focused) {
            fieldFocused = true
            fieldValue = fieldValue.copy(selection = TextRange(0, fieldValue.text.length))
        } else if (fieldFocused) {
            fieldFocused = false
            commitTextField()
        }
    }

    fun handleFieldKey(event: KeyEvent): Boolean {
        val enter = event.type == KeyEventType.KeyDown &&
            (event.key == Key.Enter || event.key == Key.NumPadEnter)
        if (!enter) return false
        commitTextField()
        fieldFocused = false
        return true
    }

    fun handleNavigationKey(event: KeyEvent): Boolean {
        val nextDraft = applyNavigationKey(event, spec, draft) ?: return false
        update(nextDraft)
        return true
    }

    fun commitTextField(): Double {
        val parsed = spec.parse(fieldValue.text)
        val committed = if (parsed == null) draft else draft.set(parsed)
        update(committed, withHaptic = false, syncText = true)
        return committed.value
    }

    fun dragBy(delta: Float) {
        dragTo((visualValue + delta).toDouble())
    }

    fun dragTo(raw: Double) {
        val clamped = raw.coerceIn(spec.min, spec.lastValue)
        update(draft.set(clamped), visual = clamped)
    }

    fun update(
        newDraft: NumericSelectorDraft,
        visual: Double = newDraft.value,
        withHaptic: Boolean = true,
        syncText: Boolean = true,
    ) {
        val changed = newDraft.value != draft.value
        draft = newDraft
        visualValue = visual.toFloat()
        if (syncText) fieldValue = TextFieldValue(spec.formatNumber(newDraft.value))
        if (changed && withHaptic) tick()
    }

    private fun tick() {
        val nowMs = System.nanoTime() / 1_000_000L
        if (throttle.shouldTick(nowMs)) {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
    }
}

private fun applyNavigationKey(
    event: KeyEvent,
    spec: NumericSelectorSpec,
    draft: NumericSelectorDraft,
): NumericSelectorDraft? {
    if (event.type != KeyEventType.KeyDown) return null
    return when (event.key) {
        Key.DirectionRight, Key.DirectionUp, Key.NumPadDirectionRight, Key.NumPadDirectionUp -> draft.adjust(1)
        Key.DirectionLeft, Key.DirectionDown, Key.NumPadDirectionLeft, Key.NumPadDirectionDown -> draft.adjust(-1)
        Key.PageUp, Key.NumPadPageUp -> draft.adjust(1, 10)
        Key.PageDown, Key.NumPadPageDown -> draft.adjust(-1, 10)
        Key.MoveHome, Key.NumPadMoveHome -> draft.set(spec.min)
        Key.MoveEnd, Key.NumPadMoveEnd -> draft.set(spec.lastValue)
        else -> null
    }
}

@Composable
private fun GrabHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
    }
}

@Composable
private fun SheetHeader(label: String, onCancel: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onCancel,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(stringResource(R.string.comp_cancel))
        }
    }
}

private data class ValueFieldUi(
    val fieldValue: TextFieldValue,
    val focused: Boolean,
    val displayedValue: Double,
)

@Composable
private fun ValueRow(
    spec: NumericSelectorSpec,
    ui: ValueFieldUi,
    onFieldValueChange: (TextFieldValue) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onDoneIme: () -> Unit,
    onKey: (KeyEvent) -> Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Bottom,
    ) {
        BasicTextField(
            value = ui.fieldValue,
            onValueChange = onFieldValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.displayMedium.copy(
                fontSize = 48.sp,
                lineHeight = 52.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onDoneIme() }),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .width(140.dp)
                .onFocusChanged { state -> onFocusChanged(state.isFocused) }
                .onPreviewKeyEvent(onKey)
                .semantics {
                    contentDescription = spec.label
                    stateDescription = spec.formatWithUnit(ui.displayedValue)
                    liveRegion = LiveRegionMode.Polite
                },
            decorationBox = { innerTextField ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    innerTextField()
                    HorizontalDivider(
                        thickness = 2.dp,
                        color = if (ui.focused) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    )
                }
            },
        )
        if (spec.unit.isNotBlank()) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = spec.unit,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
    }
}

@Composable
private fun WasRow(
    spec: NumericSelectorSpec,
    originalValue: Double,
    onReset: () -> Unit,
    onDefault: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.comp_numeric_was, spec.formatWithUnit(originalValue)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(8.dp))
        LinkAction(stringResource(R.string.comp_numeric_reset), onClick = onReset)
        Spacer(Modifier.width(8.dp))
        LinkAction(
            stringResource(R.string.comp_numeric_default, spec.formatNumber(spec.snappedDefault)),
            onClick = onDefault,
        )
    }
}

@Composable
private fun LinkAction(label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

private data class RulerCallbacks(
    val onDragBy: (Float) -> Unit,
    val onDragVisual: (Double) -> Unit,
    val onSetValue: (Double) -> Unit,
    val onAdjust: (direction: Int, multiplier: Int) -> Unit,
    val incLabel: String,
    val decLabel: String,
)

@Composable
private fun RulerControl(
    spec: NumericSelectorSpec,
    value: Double,
    visualValue: Double,
    tuning: NumericSelectorTuning,
    callbacks: RulerCallbacks,
) {
    val density = LocalDensity.current
    val stepPx = with(density) { tuning.rulerDpPerStep.dp.toPx() }
    val scope = rememberCoroutineScope()
    var glideJob by remember { mutableStateOf<Job?>(null) }
    val latestVisual by rememberUpdatedState(visualValue)
    val latestSpec by rememberUpdatedState(spec)

    val draggableState = rememberDraggableState { deltaPx ->
        glideJob?.cancel()
        callbacks.onDragBy(-(deltaPx / stepPx) * latestSpec.step.toFloat())
    }

    fun startGlide(velocityPxPerSec: Float) {
        glideJob?.cancel()
        val velocity = -(velocityPxPerSec / 1000f / stepPx) * spec.step.toFloat()
        val minVelocity = tuning.rulerMinVelocityStepsPerMs * spec.step.toFloat()
        if (abs(velocity) < minVelocity) return
        glideJob = scope.launch {
            var visual = latestVisual
            var v = velocity.toDouble()
            var lastNanos = 0L
            withFrameNanos { lastNanos = it }
            var stopped = false
            while (isActive && !stopped && abs(v) >= minVelocity) {
                withFrameNanos { now ->
                    val dtMs = ((now - lastNanos) / 1_000_000f).coerceAtLeast(0f)
                    lastNanos = now
                    if (dtMs > 0f) {
                        visual = (visual + v * dtMs).coerceIn(spec.min, spec.lastValue)
                        callbacks.onDragVisual(visual)
                        if (visual <= spec.min || visual >= spec.lastValue) {
                            stopped = true
                        }
                        v *= tuning.rulerFriction.toDouble().pow((dtMs / 16f).toDouble())
                    }
                }
            }
        }
    }

    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .systemGestureExclusion()
            .draggable(
                state = draggableState,
                orientation = Orientation.Horizontal,
                onDragStarted = { glideJob?.cancel() },
                onDragStopped = { velocity -> startGlide(velocity) },
            )
            .pointerInput(tuning.wheelPxPerStep) {
                var accumulated = 0f
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Scroll) {
                            val change = event.changes.firstOrNull()
                            if (change != null) {
                                val delta = change.scrollDelta
                                accumulated += delta.y + delta.x
                                val steps = (accumulated / tuning.wheelPxPerStep).toInt()
                                if (steps != 0) {
                                    accumulated -= steps * tuning.wheelPxPerStep
                                    callbacks.onAdjust(-steps, 1)
                                }
                                change.consume()
                            }
                        }
                    }
                }
            }
            .focusable()
            .semantics {
                contentDescription = spec.label
                stateDescription = spec.formatWithUnit(value)
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value.toFloat(),
                    range = spec.min.toFloat()..spec.lastValue.toFloat(),
                    steps = spec.progressSteps,
                )
                setProgress { target ->
                    callbacks.onSetValue(target.toDouble())
                    true
                }
                customActions = listOf(
                    CustomAccessibilityAction(callbacks.incLabel) {
                        callbacks.onAdjust(1, 1)
                        true
                    },
                    CustomAccessibilityAction(callbacks.decLabel) {
                        callbacks.onAdjust(-1, 1)
                        true
                    },
                )
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.background),
        ) {
            RulerCanvas(spec = spec, visualValue = visualValue, tuning = tuning)
            RulerEdgeFades()
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(2.dp)
                    .height(72.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

@Composable
private fun RulerCanvas(
    spec: NumericSelectorSpec,
    visualValue: Double,
    tuning: NumericSelectorTuning,
) {
    val textMeasurer = rememberTextMeasurer()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val density = LocalDensity.current
    val stepPx = with(density) { tuning.rulerDpPerStep.dp.toPx() }
    val tickColor = muted.copy(alpha = 0.55f)
    val majorColor = muted.copy(alpha = 0.9f)
    val labelStyle = TextStyle(
        fontSize = 11.sp,
        color = muted,
        fontFeatureSettings = "tnum",
    )

    Canvas(Modifier.fillMaxSize()) {
        val centerX = size.width / 2f
        val base = ((visualValue - spec.min) / spec.step).roundToInt()
        val radius = ceil(centerX / stepPx).toInt() + 1
        val tickTop = 18.dp.toPx()
        val majorTop = 14.dp.toPx()
        val tickHeight = 20.dp.toPx()
        val majorHeight = 30.dp.toPx()
        val labelTop = 50.dp.toPx()
        val stroke = 1.dp.toPx()
        for (i in -radius..radius) {
            val index = base + i
            val tickValue = spec.min + index * spec.step
            if (tickValue < spec.min - 1e-6 || tickValue > spec.lastValue + 1e-6) continue
            val x = centerX + ((tickValue - visualValue) / spec.step).toFloat() * stepPx
            val major = index % 5 == 0
            drawLine(
                color = if (major) majorColor else tickColor,
                start = Offset(x, if (major) majorTop else tickTop),
                end = Offset(x, if (major) majorTop + majorHeight else tickTop + tickHeight),
                strokeWidth = stroke,
            )
            if (major) {
                val layout = textMeasurer.measure(spec.formatNumber(tickValue), labelStyle)
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(x - layout.size.width / 2f, labelTop),
                )
            }
        }
    }
}

@Composable
private fun BoxScope.RulerEdgeFades() {
    val background = MaterialTheme.colorScheme.background
    Box(
        modifier = Modifier
            .align(Alignment.CenterStart)
            .fillMaxHeight()
            .width(48.dp)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(background, background.copy(alpha = 0f)),
                ),
            ),
    )
    Box(
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .width(48.dp)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(background.copy(alpha = 0f), background),
                ),
            ),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickPicks(
    spec: NumericSelectorSpec,
    oldValue: Double,
    selected: Double,
    onPick: (Double) -> Unit,
) {
    val picks = remember(spec, oldValue) { spec.quickPicks(oldValue) }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        picks.forEach { pick ->
            QuickPickChip(
                label = spec.formatWithUnit(pick),
                selected = pick == selected,
                onClick = { onPick(pick) },
            )
        }
    }
}

@Composable
private fun QuickPickChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    val accent = MaterialTheme.colorScheme.primary
    val line = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(shape)
            .border(1.dp, line, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PlusMinusRow(
    spec: NumericSelectorSpec,
    mode: NumericSelectorMode,
    tuning: NumericSelectorTuning,
    onAdjust: (direction: Int, multiplier: Int) -> Unit,
) {
    val hint = when (mode) {
        NumericSelectorMode.Ruler -> stringResource(R.string.comp_numeric_hint_ruler)
        NumericSelectorMode.QuickPicks -> stringResource(R.string.comp_numeric_hint_quick_picks)
        NumericSelectorMode.PlusMinus -> stringResource(R.string.comp_numeric_hint_plus_minus)
    }
    val unitSuffix = if (spec.unit.isBlank()) "" else " ${spec.unit}"
    val range = stringResource(
        R.string.comp_numeric_range,
        spec.formatNumber(spec.min),
        spec.formatNumber(spec.max),
        unitSuffix,
        spec.formatNumber(spec.step),
    )
    val rangeLine = if (mode == NumericSelectorMode.PlusMinus) {
        range + stringResource(R.string.comp_numeric_few_values)
    } else {
        range
    }
    val stepLabel = spec.formatNumber(spec.step)
    Row(
        modifier = Modifier.fillMaxWidth().padding(
            top = if (mode == NumericSelectorMode.PlusMinus) 0.dp else 12.dp,
            bottom = 12.dp,
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HoldRepeatButton(
            contentDescription = stringResource(R.string.comp_numeric_decrease, stepLabel),
            symbol = "−",
            tuning = tuning,
            onClick = { onAdjust(-1, 1) },
            onRepeat = { multiplier -> onAdjust(-1, multiplier) },
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Text(
                text = rangeLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        HoldRepeatButton(
            contentDescription = stringResource(R.string.comp_numeric_increase, stepLabel),
            symbol = "+",
            tuning = tuning,
            onClick = { onAdjust(1, 1) },
            onRepeat = { multiplier -> onAdjust(1, multiplier) },
        )
    }
}

@Composable
private fun HoldRepeatButton(
    contentDescription: String,
    symbol: String,
    tuning: NumericSelectorTuning,
    onClick: () -> Unit,
    onRepeat: (Int) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val suppressClick = remember { mutableStateOf(false) }

    LaunchedEffect(pressed) {
        if (!pressed) return@LaunchedEffect
        suppressClick.value = false
        delay(tuning.holdDelayMs)
        var repeats = 0
        while (isActive) {
            repeats++
            suppressClick.value = true
            val multiplier = if (repeats > tuning.accelerateAfter) tuning.accelerateMultiplier else 1
            onRepeat(multiplier)
            delay(tuning.repeatMs)
        }
    }

    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = {
                    if (suppressClick.value) {
                        suppressClick.value = false
                    } else {
                        onClick()
                    }
                },
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        if (symbol == "−") {
            Icon(
                imageVector = Icons.Outlined.Remove,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp),
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Suppress("UnusedPrivateMember")
@Preview(name = "Numeric selector light", showBackground = true, widthDp = 411, heightDp = 891)
@Composable
private fun NumericSelectorPreviewLight() {
    NumericSelectorPreview(darkTheme = false)
}

@Suppress("UnusedPrivateMember")
@Preview(name = "Numeric selector dark", showBackground = true, widthDp = 411, heightDp = 891)
@Composable
private fun NumericSelectorPreviewDark() {
    NumericSelectorPreview(darkTheme = true)
}

@Composable
private fun NumericSelectorPreview(darkTheme: Boolean) {
    val spec = remember {
        NumericSelectorSpec(
            label = "Remind before a passport expires",
            unit = "days",
            min = 60.0,
            max = 365.0,
            step = 5.0,
            defaultValue = 180.0,
        )
    }
    NomadTrackTheme(darkTheme = darkTheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                NumericSelectorContent(
                    spec = spec,
                    initialValue = 240.0,
                    onConfirm = {},
                    onCancel = {},
                )
            }
        }
    }
}
