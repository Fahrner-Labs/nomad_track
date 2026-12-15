package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import kotlinx.datetime.LocalDate

enum class StatusLevel { GOOD, NORMAL, WARNING, DANGER }

val StatusLevel.isLoud: Boolean
    get() = this == StatusLevel.WARNING || this == StatusLevel.DANGER

enum class LimitKind { SCHENGEN, TAX, STAY_PERMISSION }

enum class LimitReminderStepKind { WARNING, DANGER, SEVEN_DAYS, REACHED }

data class LimitReminderStep(
    val kind: LimitReminderStepKind,
    val atDaysUsed: Int,
)

enum class DocumentKind {
    PASSPORT,
    RESIDENCE_PERMIT_OR_LONG_TERM_VISA,
    STAY_PERMISSION,
    OTHER_DOCUMENT,
}

data class StatusThresholds(
    val schengenWarningDays: Int? = null,
    val taxWarningDays: Int? = null,
    val stayPermissionWarningPercent: Int? = null,
    val passportWarningDays: Int? = null,
    val residencePermitWarningDays: Int? = null,
    val otherDocumentWarningDays: Int? = null,
) {
    fun warningLead(kind: WarningLeadKind): Int {
        val stored = when (kind) {
            WarningLeadKind.SCHENGEN -> schengenWarningDays
            WarningLeadKind.TAX -> taxWarningDays
            WarningLeadKind.STAY_PERMISSION -> stayPermissionWarningPercent
            WarningLeadKind.PASSPORT -> passportWarningDays
            WarningLeadKind.RESIDENCE_PERMIT -> residencePermitWarningDays
            WarningLeadKind.OTHER_DOCUMENT -> otherDocumentWarningDays
        }
        return (stored ?: kind.defaultValue).coerceIn(kind.range)
    }

    fun withWarningLead(kind: WarningLeadKind, value: Int): StatusThresholds {
        val clamped = value.coerceIn(kind.range)
        return when (kind) {
            WarningLeadKind.SCHENGEN -> copy(schengenWarningDays = clamped)
            WarningLeadKind.TAX -> copy(taxWarningDays = clamped)
            WarningLeadKind.STAY_PERMISSION -> copy(stayPermissionWarningPercent = clamped)
            WarningLeadKind.PASSPORT -> copy(passportWarningDays = clamped)
            WarningLeadKind.RESIDENCE_PERMIT -> copy(residencePermitWarningDays = clamped)
            WarningLeadKind.OTHER_DOCUMENT -> copy(otherDocumentWarningDays = clamped)
        }
    }

    fun resetWarningLeads(): StatusThresholds = Default

    companion object {
        val Default = StatusThresholds()
    }
}

object StatusThresholdDefaults {
    const val STAY_PERMISSION_WARNING_PERCENT = 20
    const val PASSPORT_WARNING_DAYS = 180
    const val PASSPORT_DANGER_DAYS = 90
    const val RESIDENCE_PERMIT_WARNING_DAYS = 90
    const val RESIDENCE_PERMIT_DANGER_DAYS = 45
    const val OTHER_DOCUMENT_WARNING_DAYS = 90
    const val OTHER_DOCUMENT_DANGER_DAYS = 30

    val LIMIT_WARNING_DAYS_RANGE = 5..45
    val STAY_PERMISSION_WARNING_PERCENT_RANGE = 10..50
    val DOCUMENT_WARNING_DAYS_RANGE = 60..365

    fun limitWarningDays(limitDays: Int): Int {
        val days = limitDays.coerceAtLeast(0)
        return maxOf(days * 20 / 100, minOf(7, days / 3))
    }

    fun limitDangerDays(limitDays: Int): Int {
        val days = limitDays.coerceAtLeast(0)
        return maxOf(days * 5 / 100, minOf(2, maxOf(1, days / 10)))
    }
}

enum class WarningLeadUnit { DAYS, PERCENT }

enum class WarningLeadKind(
    val defaultValue: Int,
    val range: IntRange,
    val unit: WarningLeadUnit,
) {
    SCHENGEN(
        StatusThresholdDefaults.limitWarningDays(SCHENGEN_THRESHOLD_DAYS),
        StatusThresholdDefaults.LIMIT_WARNING_DAYS_RANGE,
        WarningLeadUnit.DAYS,
    ),
    TAX(
        StatusThresholdDefaults.limitWarningDays(RESIDENCY_THRESHOLD_DAYS - 1),
        StatusThresholdDefaults.LIMIT_WARNING_DAYS_RANGE,
        WarningLeadUnit.DAYS,
    ),
    STAY_PERMISSION(
        StatusThresholdDefaults.STAY_PERMISSION_WARNING_PERCENT,
        StatusThresholdDefaults.STAY_PERMISSION_WARNING_PERCENT_RANGE,
        WarningLeadUnit.PERCENT,
    ),
    PASSPORT(
        StatusThresholdDefaults.PASSPORT_WARNING_DAYS,
        StatusThresholdDefaults.DOCUMENT_WARNING_DAYS_RANGE,
        WarningLeadUnit.DAYS,
    ),
    RESIDENCE_PERMIT(
        StatusThresholdDefaults.RESIDENCE_PERMIT_WARNING_DAYS,
        StatusThresholdDefaults.DOCUMENT_WARNING_DAYS_RANGE,
        WarningLeadUnit.DAYS,
    ),
    OTHER_DOCUMENT(
        StatusThresholdDefaults.OTHER_DOCUMENT_WARNING_DAYS,
        StatusThresholdDefaults.DOCUMENT_WARNING_DAYS_RANGE,
        WarningLeadUnit.DAYS,
    ),
}

sealed interface StatusCheck {
    data class Limit(
        val kind: LimitKind,
        val limitDays: Int,
        val daysUsed: Int,
    ) : StatusCheck

    data class Expiry(
        val kind: DocumentKind,
        val daysLeft: Int,
    ) : StatusCheck
}

fun statusLevel(
    check: StatusCheck,
    thresholds: StatusThresholds = StatusThresholds.Default,
): StatusLevel = when (check) {
    is StatusCheck.Limit -> limitStatus(check, thresholds)
    is StatusCheck.Expiry -> expiryStatus(check, thresholds)
}

fun taxLimitStatusLevel(
    daysUsed: Int,
    thresholdDays: Int = RESIDENCY_THRESHOLD_DAYS,
    thresholds: StatusThresholds = StatusThresholds.Default,
): StatusLevel = statusLevel(
    StatusCheck.Limit(
        kind = LimitKind.TAX,
        limitDays = (thresholdDays - 1).coerceAtLeast(0),
        daysUsed = daysUsed,
    ),
    thresholds = thresholds,
)

fun PersonalDocumentType.documentKind(): DocumentKind = when (this) {
    PersonalDocumentType.PASSPORT -> DocumentKind.PASSPORT
    PersonalDocumentType.RESIDENCE_PERMIT -> DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA
    PersonalDocumentType.ID_CARD,
    PersonalDocumentType.DRIVERS_LICENSE,
    PersonalDocumentType.OTHER,
    -> DocumentKind.OTHER_DOCUMENT
}

fun VisaType.documentKind(maxStayDays: Int?): DocumentKind = when (this) {
    VisaType.RESIDENCE,
    VisaType.WORK,
    VisaType.STUDENT,
    -> DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA

    VisaType.TOURIST,
    VisaType.BUSINESS,
    VisaType.TRANSIT,
    VisaType.NO_VISA_REQUIRED,
    VisaType.OTHER,
    -> if (maxStayDays != null) DocumentKind.STAY_PERMISSION else DocumentKind.OTHER_DOCUMENT
}

fun personalDocumentStatusLevel(
    type: PersonalDocumentType,
    daysRemaining: Int?,
    thresholds: StatusThresholds = StatusThresholds.Default,
): StatusLevel = if (daysRemaining == null) {
    StatusLevel.NORMAL
} else {
    statusLevel(StatusCheck.Expiry(type.documentKind(), daysRemaining), thresholds)
}

fun visaStatusLevel(
    type: VisaType,
    maxStayDays: Int?,
    daysUntilExpiry: Int,
    daysUsedInCountry: Int? = null,
    thresholds: StatusThresholds = StatusThresholds.Default,
): StatusLevel {
    val kind = type.documentKind(maxStayDays)
    val expiry = statusLevel(StatusCheck.Expiry(kind, daysUntilExpiry), thresholds)
    if (kind != DocumentKind.STAY_PERMISSION || maxStayDays == null || daysUsedInCountry == null) {
        return expiry
    }
    val stay = statusLevel(
        StatusCheck.Limit(LimitKind.STAY_PERMISSION, maxStayDays, daysUsedInCountry),
        thresholds,
    )
    return maxOf(expiry, stay)
}

enum class StatusItemKind { LIMIT, DOCUMENT }

data class StatusCandidate<T>(
    val item: T,
    val level: StatusLevel,
    val kind: StatusItemKind,
    val consequenceDate: LocalDate,
)

fun <T> selectLoudElement(candidates: Iterable<StatusCandidate<T>>): StatusCandidate<T>? =
    candidates.minWithOrNull(
        compareBy(
            { -it.level.ordinal },
            { it.consequenceDate },
            { if (it.kind == StatusItemKind.LIMIT) 0 else 1 },
        ),
    )

private fun limitStatus(
    check: StatusCheck.Limit,
    thresholds: StatusThresholds,
): StatusLevel {
    val limitDays = check.limitDays.coerceAtLeast(0)
    val dangerLead = limitDangerLead(limitDays)
    val warningLead = limitWarningLead(check.kind, limitDays, thresholds)
    val daysLeft = limitDays - check.daysUsed
    val level = when {
        daysLeft <= dangerLead -> StatusLevel.DANGER
        daysLeft <= warningLead -> StatusLevel.WARNING
        else -> StatusLevel.NORMAL
    }
    return if (check.kind == LimitKind.TAX && level == StatusLevel.DANGER) {
        StatusLevel.WARNING
    } else {
        level
    }
}

private fun limitDangerLead(limitDays: Int): Int =
    StatusThresholdDefaults.limitDangerDays(limitDays.coerceAtLeast(0))

private fun limitWarningLead(
    kind: LimitKind,
    limitDays: Int,
    thresholds: StatusThresholds,
): Int {
    val days = limitDays.coerceAtLeast(0)
    val dangerLead = limitDangerLead(days)
    val defaultWarningLead = StatusThresholdDefaults.limitWarningDays(days)
    return when (kind) {
        LimitKind.SCHENGEN -> resolveLimitWarningDays(
            stored = thresholds.schengenWarningDays,
            default = defaultWarningLead,
            dangerLead = dangerLead,
        )

        LimitKind.TAX -> resolveLimitWarningDays(
            stored = thresholds.taxWarningDays,
            default = defaultWarningLead,
            dangerLead = dangerLead,
        )

        LimitKind.STAY_PERMISSION -> {
            val percent = (
                thresholds.stayPermissionWarningPercent
                    ?: StatusThresholdDefaults.STAY_PERMISSION_WARNING_PERCENT
                ).coerceIn(StatusThresholdDefaults.STAY_PERMISSION_WARNING_PERCENT_RANGE)
            val warningDays = maxOf(days * percent / 100, minOf(7, days / 3))
            maxOf(warningDays, dangerLead)
        }
    }
}

/** Warning lead in days-left for a limit reminder; mirrors [limitStatus]'s warning point. */
fun limitReminderWarningLead(
    check: StatusCheck.Limit,
    thresholds: StatusThresholds = StatusThresholds.Default,
): Int = limitWarningLead(check.kind, check.limitDays, thresholds)

/**
 * Limit reminder steps in days used, earliest first: the warning point, the danger point
 * (when the limit has one; tax-type limits cap at Warning and have no danger step),
 * 7 days, and the day the limit is reached.
 */
fun limitReminderSteps(
    check: StatusCheck.Limit,
    thresholds: StatusThresholds = StatusThresholds.Default,
): List<LimitReminderStep> {
    val limitDays = check.limitDays.coerceAtLeast(0)
    val warningLead = limitReminderWarningLead(check, thresholds)
    val reachedUsed = if (check.kind == LimitKind.TAX) limitDays + 1 else limitDays
    val byThreshold = linkedMapOf<Int, LimitReminderStep>()
    fun addIfAbsent(step: LimitReminderStep) {
        if (step.atDaysUsed !in byThreshold) byThreshold[step.atDaysUsed] = step
    }
    addIfAbsent(LimitReminderStep(LimitReminderStepKind.REACHED, reachedUsed))
    if (check.kind != LimitKind.TAX) {
        val dangerUsed = (limitDays - limitDangerLead(limitDays)).coerceAtLeast(0)
        addIfAbsent(LimitReminderStep(LimitReminderStepKind.DANGER, dangerUsed))
    }
    val warningUsed = (limitDays - warningLead).coerceAtLeast(0)
    addIfAbsent(LimitReminderStep(LimitReminderStepKind.WARNING, warningUsed))
    val sevenUsed = (limitDays - 7).coerceAtLeast(0)
    addIfAbsent(LimitReminderStep(LimitReminderStepKind.SEVEN_DAYS, sevenUsed))
    return byThreshold.values.sortedBy { it.atDaysUsed }
}

private fun resolveLimitWarningDays(
    stored: Int?,
    default: Int,
    dangerLead: Int,
): Int {
    val base = if (stored == null) {
        default
    } else {
        stored.coerceIn(StatusThresholdDefaults.LIMIT_WARNING_DAYS_RANGE)
    }
    return maxOf(base, dangerLead)
}

fun expiryDangerDays(kind: DocumentKind): Int = when (kind) {
    DocumentKind.PASSPORT -> StatusThresholdDefaults.PASSPORT_DANGER_DAYS
    DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA,
    DocumentKind.STAY_PERMISSION,
    -> StatusThresholdDefaults.RESIDENCE_PERMIT_DANGER_DAYS
    DocumentKind.OTHER_DOCUMENT -> StatusThresholdDefaults.OTHER_DOCUMENT_DANGER_DAYS
}

fun expiryWarningDays(
    kind: DocumentKind,
    thresholds: StatusThresholds = StatusThresholds.Default,
): Int {
    val defaultWarning: Int
    val storedWarning: Int?
    when (kind) {
        DocumentKind.PASSPORT -> {
            defaultWarning = StatusThresholdDefaults.PASSPORT_WARNING_DAYS
            storedWarning = thresholds.passportWarningDays
        }

        DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA,
        DocumentKind.STAY_PERMISSION,
        -> {
            defaultWarning = StatusThresholdDefaults.RESIDENCE_PERMIT_WARNING_DAYS
            storedWarning = thresholds.residencePermitWarningDays
        }

        DocumentKind.OTHER_DOCUMENT -> {
            defaultWarning = StatusThresholdDefaults.OTHER_DOCUMENT_WARNING_DAYS
            storedWarning = thresholds.otherDocumentWarningDays
        }
    }
    return resolveDocumentWarningDays(storedWarning, defaultWarning, expiryDangerDays(kind))
}

/** Expiry reminder steps in days left, tightest first: day, 7 days, danger, warning. */
fun expiryReminderSteps(
    kind: DocumentKind,
    thresholds: StatusThresholds = StatusThresholds.Default,
): List<Int> = listOf(
    0,
    7,
    expiryDangerDays(kind),
    expiryWarningDays(kind, thresholds),
).distinct().sorted()

fun visaReminderSteps(
    type: VisaType,
    maxStayDays: Int?,
    thresholds: StatusThresholds = StatusThresholds.Default,
): List<Int> = expiryReminderSteps(type.documentKind(maxStayDays), thresholds)

private fun expiryStatus(
    check: StatusCheck.Expiry,
    thresholds: StatusThresholds,
): StatusLevel {
    val warningDays = expiryWarningDays(check.kind, thresholds)
    val dangerDays = expiryDangerDays(check.kind)
    return when {
        check.daysLeft < 0 || check.daysLeft <= dangerDays -> StatusLevel.DANGER
        check.daysLeft <= warningDays -> StatusLevel.WARNING
        else -> StatusLevel.NORMAL
    }
}

private fun resolveDocumentWarningDays(
    stored: Int?,
    default: Int,
    dangerDays: Int,
): Int {
    val base = if (stored == null) {
        default
    } else {
        stored.coerceIn(StatusThresholdDefaults.DOCUMENT_WARNING_DAYS_RANGE)
    }
    return maxOf(base, dangerDays)
}
