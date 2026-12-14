package com.fahrnerlabs.nomadtrack.ui.components

import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

enum class NumericSelectorMode { PlusMinus, QuickPicks, Ruler }

/**
 * The prototype's `TUNE` constants, in one place. Distances are dp so the feel
 * is density-independent; friction is per 16 ms frame and velocity in steps per
 * ms, matching the prototype's inertia loop.
 */
data class NumericSelectorTuning(
    val rulerDpPerStep: Float = 14f,
    val rulerFriction: Float = 0.94f,
    val rulerMinVelocityStepsPerMs: Float = 0.015f,
    val holdDelayMs: Long = 380,
    val repeatMs: Long = 90,
    val accelerateAfter: Int = 8,
    val accelerateMultiplier: Int = 3,
    val hapticMinGapMs: Long = 35,
    val wheelPxPerStep: Float = 40f,
    val smallRangeMaxValues: Int = 10,
    val mediumRangeMaxValues: Int = 30,
) {
    companion object {
        val Default = NumericSelectorTuning()
    }
}

/**
 * Product-neutral numeric range. The field owns min, max and step; every value
 * (typed, dragged or stepped) is snapped onto the grid `min + k * step` inside
 * the range. `max` is inclusive when it lies on the grid.
 */
data class NumericSelectorSpec(
    val label: String,
    val unit: String,
    val min: Double,
    val max: Double,
    val step: Double,
    val defaultValue: Double,
) {
    init {
        require(min.isFinite() && max.isFinite()) { "min and max must be finite" }
        require(step.isFinite() && step > 0.0) { "step must be finite and greater than zero" }
        require(max >= min) { "max must be greater than or equal to min" }
        require(defaultValue.isFinite()) { "defaultValue must be finite" }
    }

    val valueCount: Int = floor((max - min) / step + EPSILON).toInt() + 1
    val lastValue: Double = clean(min + (valueCount - 1) * step)
    val snappedDefault: Double get() = snap(defaultValue)
    val progressSteps: Int get() = (valueCount - 2).coerceAtLeast(0)

    fun snap(raw: Double): Double {
        if (!raw.isFinite()) return min
        val index = ((raw - min) / step).roundToInt().coerceIn(0, valueCount - 1)
        return clean(min + index * step)
    }

    fun advance(from: Double, direction: Int, multiplier: Int = 1): Double {
        val currentIndex = ((snap(from) - min) / step).roundToInt()
        val target = (currentIndex + direction * multiplier).coerceIn(0, valueCount - 1)
        return clean(min + target * step)
    }

    fun parse(text: String): Double? =
        text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    fun formatNumber(value: Double): String {
        val rounded = clean(value)
        if (rounded == floor(rounded) && abs(rounded) < 1e15) {
            return rounded.toLong().toString()
        }
        val text = String.format(Locale.US, "%.9f", rounded).trimEnd('0').trimEnd('.')
        return if (text == "-0") "0" else text
    }

    fun formatWithUnit(value: Double): String {
        val formatted = formatNumber(value)
        return if (unit.isBlank()) formatted else "$formatted $unit"
    }

    fun mode(tuning: NumericSelectorTuning = NumericSelectorTuning.Default): NumericSelectorMode = when {
        valueCount <= tuning.smallRangeMaxValues -> NumericSelectorMode.PlusMinus
        valueCount <= tuning.mediumRangeMaxValues -> NumericSelectorMode.QuickPicks
        else -> NumericSelectorMode.Ruler
    }

    fun quickPicks(oldValue: Double): List<Double> {
        val span = lastValue - min
        return listOf(
            min,
            snappedDefault,
            snap(oldValue),
            snap(min + span * 0.25),
            snap(min + span * 0.5),
            snap(min + span * 0.75),
            lastValue,
        )
            .map(::snap)
            .distinct()
            .sorted()
            .take(7)
    }

    private fun clean(value: Double): Double {
        val rounded = Math.round(value * 1_000_000_000.0) / 1_000_000_000.0
        return if (rounded == 0.0) 0.0 else rounded
    }

    private companion object {
        const val EPSILON = 1e-9
    }
}

/**
 * The uncommitted edit while the sheet is open. [originalValue] is the old
 * value shown on the "Was ..." line; Reset restores it, and it never changes
 * until the user confirms.
 */
data class NumericSelectorDraft(
    val spec: NumericSelectorSpec,
    val originalValue: Double,
    val value: Double,
) {
    fun set(raw: Double): NumericSelectorDraft {
        val snapped = spec.snap(raw)
        return if (snapped == value) this else copy(value = snapped)
    }

    fun setFromText(text: String): NumericSelectorDraft {
        val parsed = spec.parse(text) ?: return this
        return set(parsed)
    }

    fun adjust(direction: Int, multiplier: Int = 1): NumericSelectorDraft =
        set(spec.advance(value, direction, multiplier))

    fun reset(): NumericSelectorDraft =
        if (value == originalValue) this else copy(value = originalValue)

    fun restoreDefault(): NumericSelectorDraft = set(spec.snappedDefault)

    companion object {
        fun open(spec: NumericSelectorSpec, initialValue: Double): NumericSelectorDraft {
            val snapped = spec.snap(initialValue)
            return NumericSelectorDraft(spec, snapped, snapped)
        }
    }
}

/** Lets at most one haptic tick through per [minGapMs]. */
class HapticTickThrottle(private val minGapMs: Long) {
    private var lastTickMs: Long? = null

    fun shouldTick(nowMs: Long): Boolean {
        val last = lastTickMs
        if (last != null && nowMs - last < minGapMs) return false
        lastTickMs = nowMs
        return true
    }
}
