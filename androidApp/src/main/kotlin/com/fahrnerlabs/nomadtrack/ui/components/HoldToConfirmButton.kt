package com.fahrnerlabs.nomadtrack.ui.components

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.theme.button
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

private const val RUN_BACK_MILLIS = 250f
private const val ALMOST_THERE_RATIO = 0.85f

/** The action-specific words of one hold button; the interaction copy is generic. */
@Immutable
data class HoldToConfirmStrings(
    val label: String,
    val doneLabel: String,
    val cancelledHint: String,
    val doneHint: String,
    val a11yActionLabel: String,
    val confirmTitle: String,
    val confirmBody: String,
    val confirmButtonLabel: String,
)

private enum class HoldPhase { Rest, Holding, Cancelled, Done }

private val HoldLabelStyle = TextStyle(
    fontSize = 14.sp,
    lineHeight = 17.sp,
    fontWeight = FontWeight.SemiBold,
)

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * The one hold-to-confirm control (docs/design/components.md): a 2 s linear danger
 * fill, a 250 ms ease-out run-back on early release, haptic ticks, a reduced-motion
 * stepped form, and a screen-reader custom action with an extra confirm dialog.
 */
@Composable
@Suppress("LongMethod")
fun HoldToConfirmButton(
    strings: HoldToConfirmStrings,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    holdMillis: Int = 2_000,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    reducedMotion: Boolean = rememberReducedMotion(),
) {
    val colors = MaterialTheme.nomadColors
    val shape = MaterialTheme.shapes.button
    val haptic = LocalHapticFeedback.current
    val currentOnConfirmed by rememberUpdatedState(onConfirmed)
    val currentReduced by rememberUpdatedState(reducedMotion)

    var progress by remember { mutableFloatStateOf(0f) }
    var step by remember { mutableIntStateOf(0) }
    var pressed by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf(HoldPhase.Rest) }
    val currentPhase by rememberUpdatedState(phase)
    var showTapHint by remember { mutableStateOf(false) }
    var showConfirmDialog by rememberSaveable { mutableStateOf(false) }
    val totalSeconds = ((holdMillis + 999) / 1000).coerceAtLeast(1)

    val callbacks = HoldCallbacks(
        holdMillis = holdMillis,
        totalSeconds = totalSeconds,
        haptic = haptic,
        onPhase = { phase = it },
        onProgress = { progress = it },
        onStep = { step = it },
        onConfirmed = { currentOnConfirmed() },
    )
    HoldEffect(
        pressed = pressed,
        enabled = enabled,
        phase = phase,
        progress = progress,
        reducedMotion = currentReduced,
        callbacks = callbacks,
    )

    val label = holdLabel(phase, reducedMotion, step, totalSeconds, strings)
    val tapHint = stringResource(R.string.comp_hold_tap_hint, strings.label, strings.a11yActionLabel)
    val hint = holdHint(showTapHint, tapHint, phase, reducedMotion, progress, totalSeconds, strings)
    val buttonModifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .clip(shape)
        .background(colors.dangerCalmTint)
        .border(2.dp, colors.danger, shape)
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            trackHoldPointer(
                currentPhase = { currentPhase },
                onPressed = {
                    pressed = it
                    if (it) showTapHint = false
                },
                onTap = {
                    if (enabled && currentPhase != HoldPhase.Done) showTapHint = true
                },
            )
        }
        .semantics(mergeDescendants = true) {
            role = Role.Button
            onClick {
                if (enabled && phase != HoldPhase.Done) showTapHint = true
                true
            }
            customActions = listOf(
                CustomAccessibilityAction(strings.a11yActionLabel) {
                    if (enabled && phase != HoldPhase.Done) showConfirmDialog = true
                    true
                },
            )
        }
        .testTag("hold_confirm_button")

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HoldButtonFace(
            modifier = buttonModifier,
            progress = progress,
            phase = phase,
            label = label,
            leadingIcon = leadingIcon,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = hint,
            style = TextStyle(fontSize = 13.sp, lineHeight = 17.55.sp),
            color = if (phase == HoldPhase.Cancelled && !showTapHint) colors.ink else colors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag("hold_hint"),
        )
    }

    if (showConfirmDialog) {
        NomadDialog(
            title = strings.confirmTitle,
            body = strings.confirmBody,
            confirmLabel = strings.confirmButtonLabel,
            onConfirm = {
                showConfirmDialog = false
                onConfirmed()
            },
            onDismissRequest = { showConfirmDialog = false },
            statusMark = NomadIcons.StatusDanger,
        )
    }
}

private class HoldCallbacks(
    val holdMillis: Int,
    val totalSeconds: Int,
    val haptic: HapticFeedback,
    val onPhase: (HoldPhase) -> Unit,
    val onProgress: (Float) -> Unit,
    val onStep: (Int) -> Unit,
    val onConfirmed: () -> Unit,
)

@Composable
private fun HoldEffect(
    pressed: Boolean,
    enabled: Boolean,
    phase: HoldPhase,
    progress: Float,
    reducedMotion: Boolean,
    callbacks: HoldCallbacks,
) {
    LaunchedEffect(pressed, enabled) {
        if (pressed && enabled && phase != HoldPhase.Done) {
            callbacks.onPhase(HoldPhase.Holding)
            callbacks.onProgress(0f)
            callbacks.onStep(0)
            runHold(
                holdMillis = callbacks.holdMillis,
                totalSeconds = callbacks.totalSeconds,
                reducedMotion = reducedMotion,
                onProgress = callbacks.onProgress,
                onStep = callbacks.onStep,
                onTick = {
                    callbacks.haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                },
            )
            callbacks.onPhase(HoldPhase.Done)
            callbacks.haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            callbacks.onConfirmed()
        } else if (phase == HoldPhase.Holding) {
            callbacks.haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            callbacks.onPhase(HoldPhase.Cancelled)
            callbacks.onStep(0)
            if (reducedMotion) {
                callbacks.onProgress(0f)
            } else {
                runBack(from = progress, onProgress = callbacks.onProgress)
            }
        }
    }
}

private suspend fun runHold(
    holdMillis: Int,
    totalSeconds: Int,
    reducedMotion: Boolean,
    onProgress: (Float) -> Unit,
    onStep: (Int) -> Unit,
    onTick: () -> Unit,
) {
    val start = withFrameNanos { it }
    var lastSecond = 0
    while (true) {
        val now = withFrameNanos { it }
        val elapsedMs = (now - start) / 1_000_000f
        if (elapsedMs >= holdMillis) {
            onProgress(1f)
            return
        }
        val second = (elapsedMs / 1000f).toInt()
        if (second > lastSecond) {
            lastSecond = second
            onStep(second)
            onTick()
        }
        onProgress(progressAt(elapsedMs, second, holdMillis, totalSeconds, reducedMotion))
    }
}

private fun progressAt(
    elapsedMs: Float,
    second: Int,
    holdMillis: Int,
    totalSeconds: Int,
    reducedMotion: Boolean,
): Float = if (reducedMotion) {
    (second.toFloat() / totalSeconds).coerceIn(0f, 1f)
} else {
    (elapsedMs / holdMillis).coerceIn(0f, 1f)
}

private suspend fun runBack(
    from: Float,
    onProgress: (Float) -> Unit,
) {
    val start = withFrameNanos { it }
    while (true) {
        val now = withFrameNanos { it }
        val x = ((now - start) / 1_000_000f / RUN_BACK_MILLIS).coerceIn(0f, 1f)
        val eased = 1f - (1f - x) * (1f - x) * (1f - x)
        onProgress(from * (1f - eased))
        if (x >= 1f) {
            onProgress(0f)
            return
        }
    }
}

private suspend fun PointerInputScope.trackHoldPointer(
    currentPhase: () -> HoldPhase,
    onPressed: (Boolean) -> Unit,
    onTap: () -> Unit,
) {
    val tapTimeoutMillis = viewConfiguration.longPressTimeoutMillis
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (currentPhase() == HoldPhase.Done) return@awaitEachGesture
        down.consume()
        onPressed(true)
        val pointerId = down.id
        var downStill = true
        var tapped = false
        while (downStill) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == pointerId }
            if (change == null) {
                downStill = false
            } else {
                val outOfBounds = change.position.x < 0f ||
                    change.position.y < 0f ||
                    change.position.x > size.width ||
                    change.position.y > size.height
                if (!change.pressed || outOfBounds) {
                    change.consume()
                    tapped = !outOfBounds &&
                        change.uptimeMillis - down.uptimeMillis <= tapTimeoutMillis
                    downStill = false
                }
            }
        }
        onPressed(false)
        if (tapped) onTap()
    }
}

@Composable
private fun holdLabel(
    phase: HoldPhase,
    reducedMotion: Boolean,
    step: Int,
    totalSeconds: Int,
    strings: HoldToConfirmStrings,
): String = when {
    phase == HoldPhase.Done -> strings.doneLabel
    phase == HoldPhase.Holding && reducedMotion -> stringResource(
        R.string.comp_hold_count,
        step,
        totalSeconds,
    )
    else -> strings.label
}

@Composable
private fun holdHint(
    showTapHint: Boolean,
    tapHint: String,
    phase: HoldPhase,
    reducedMotion: Boolean,
    progress: Float,
    totalSeconds: Int,
    strings: HoldToConfirmStrings,
): String = if (showTapHint) {
    tapHint
} else {
    when (phase) {
        HoldPhase.Rest -> stringResource(R.string.comp_hold_hint, totalSeconds)
        HoldPhase.Holding -> if (reducedMotion) {
            stringResource(R.string.comp_hold_reduced)
        } else if (progress > ALMOST_THERE_RATIO) {
            stringResource(R.string.comp_hold_almost)
        } else {
            stringResource(R.string.comp_hold_holding)
        }
        HoldPhase.Cancelled -> strings.cancelledHint
        HoldPhase.Done -> strings.doneHint
    }
}

@Composable
private fun HoldButtonFace(
    modifier: Modifier,
    progress: Float,
    phase: HoldPhase,
    label: String,
    leadingIcon: ImageVector?,
) {
    val colors = MaterialTheme.nomadColors
    val fillFraction = if (phase == HoldPhase.Done) 1f else progress
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        HoldLabelRow(
            text = label,
            leadingIcon = leadingIcon,
            color = colors.danger,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            textModifier = Modifier.testTag("hold_label"),
        )
        if (progress > 0f) {
            Box(modifier = Modifier.matchParentSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fillFraction)
                        .background(colors.danger)
                        .testTag("hold_fill"),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawWithContent {
                            clipRect(right = size.width * fillFraction) {
                                this@drawWithContent.drawContent()
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    HoldLabelRow(
                        text = label,
                        leadingIcon = leadingIcon,
                        color = colors.onAccent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        textModifier = Modifier.clearAndSetSemantics {
                            testTag = "hold_label_fill"
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HoldLabelRow(
    text: String,
    leadingIcon: ImageVector?,
    color: Color,
    modifier: Modifier,
    textModifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        if (leadingIcon != null) {
            NomadIcon(
                icon = leadingIcon,
                contentDescription = null,
                tint = color,
                size = 18.dp,
            )
        }
        Text(
            text = text,
            style = HoldLabelStyle,
            color = color,
            textAlign = TextAlign.Center,
            modifier = textModifier,
        )
    }
}
