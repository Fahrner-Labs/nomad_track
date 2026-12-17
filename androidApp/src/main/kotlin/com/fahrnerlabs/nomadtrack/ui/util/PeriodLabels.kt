package com.fahrnerlabs.nomadtrack.ui.util

import androidx.compose.runtime.Composable
import com.fahrnerlabs.nomadtrack.domain.usecase.ResidencyProjection
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import com.fahrnerlabs.nomadtrack.ui.model.Rule183Ui
import com.fahrnerlabs.nomadtrack.R
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import androidx.compose.ui.res.stringResource

/** Localised label for a stats period — "2026", "tax year 2026/27", "all time". */
@Composable
fun periodLabel(period: StatsPeriod): String = when (period) {
    is StatsPeriod.CalendarYear ->
        stringResource(R.string.stats_period_calendar_year, period.year)
    is StatsPeriod.TaxYear ->
        stringResource(R.string.stats_period_tax_year, period.startYear, period.endYearTwoDigit)
    StatsPeriod.AllTime ->
        stringResource(R.string.stats_period_all_time)
}

/**
 * Localised [ResidencyProjection] sublabel a card can append to its window
 * label. Hidden (null) for [ResidencyProjection.AlreadyOver] — the progress
 * bar exceeding the threshold already signals that — and for
 * [ResidencyProjection.NoData] where there's nothing useful to say.
 */
@Composable
fun projectionLabel(
    projection: ResidencyProjection?,
    period: StatsPeriod?,
    threshold: Int = Rule183Ui.THRESHOLD_DAYS,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
): String? = when (projection) {
    is ResidencyProjection.CrossesIn -> {
        val ms = projection.date.atStartOfDayIn(timeZone).toEpochMilliseconds()
        stringResource(R.string.stats_projection_crosses, threshold, formatDayMonth(ms))
    }
    ResidencyProjection.NeverThisYear -> period?.let {
        stringResource(R.string.stats_projection_never, threshold, periodLabel(it))
    }
    else -> null
}
