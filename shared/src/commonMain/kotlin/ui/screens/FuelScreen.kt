package com.carcheck.ui.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.carcheck.domain.Garage
import com.carcheck.domain.Refuel
import com.carcheck.domain.dashboard
import com.carcheck.domain.isBackupDue
import com.carcheck.resources.Res
import com.carcheck.resources.action_add_refuel
import com.carcheck.resources.action_load_sample
import com.carcheck.resources.backup_due
import com.carcheck.resources.backup_due_action
import com.carcheck.resources.badge_full
import com.carcheck.resources.chart_description
import com.carcheck.resources.edit_refuel_label
import com.carcheck.resources.empty_refuels_message
import com.carcheck.resources.empty_refuels_title
import com.carcheck.resources.gauge_caption
import com.carcheck.resources.gauge_description
import com.carcheck.resources.ic_fuel
import com.carcheck.resources.section_consumption
import com.carcheck.resources.section_history
import com.carcheck.resources.section_this_month
import com.carcheck.resources.stat_avg_consumption
import com.carcheck.resources.stat_avg_price
import com.carcheck.resources.stat_cost_per_km
import com.carcheck.resources.stat_last_consumption
import com.carcheck.resources.stat_need_two_full
import com.carcheck.resources.stat_total_fuel
import com.carcheck.resources.title_fuel
import com.carcheck.ui.LocalFormats
import com.carcheck.ui.components.ConsumptionChart
import com.carcheck.ui.components.EmptyState
import com.carcheck.ui.components.NoticeBanner
import com.carcheck.ui.components.Panel
import com.carcheck.ui.components.RecordCard
import com.carcheck.ui.components.SectionLabel
import com.carcheck.ui.components.SpendingGauge
import com.carcheck.ui.components.Stat
import com.carcheck.ui.components.StatRow
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** Refuels tab: the spending gauge, the key figures, consumption per tank and the history. */
@Composable
fun FuelScreen(
    garage: Garage,
    today: LocalDate,
    padding: PaddingValues,
    onAdd: () -> Unit,
    onEdit: (Refuel) -> Unit,
    onLoadSample: () -> Unit,
    onBackup: () -> Unit,
) {
    val formats = LocalFormats.current
    val dashboard = remember(garage, today) { garage.dashboard(today) }
    val refuels = remember(garage) { garage.refuelsNewestFirst }
    val dash = "—"

    ScreenColumn(stringResource(Res.string.title_fuel), padding) {
        if (garage.isBackupDue(today)) {
            item {
                NoticeBanner(stringResource(Res.string.backup_due), stringResource(Res.string.backup_due_action), onBackup)
            }
        }
        if (refuels.isEmpty()) {
            item {
                EmptyState(
                    icon = Res.drawable.ic_fuel,
                    title = stringResource(Res.string.empty_refuels_title),
                    message = stringResource(Res.string.empty_refuels_message),
                    action = stringResource(Res.string.action_add_refuel),
                    onAction = onAdd,
                    secondary = stringResource(Res.string.action_load_sample).takeIf { garage.isEmpty },
                    onSecondary = onLoadSample,
                )
            }
            return@ScreenColumn
        }

        item {
            val spending = dashboard.spending
            val average = spending.monthlyAverage
            val ratio = if (average == null || average == 0.0) 0f else (spending.thisMonth / average).toFloat()
            val averageText = average?.let { formats.euro(it) } ?: dash
            Panel(Modifier.readable()) {
                SectionLabel(stringResource(Res.string.section_this_month))
                SpendingGauge(
                    ratio = ratio,
                    value = formats.euro(spending.thisMonth),
                    caption = stringResource(Res.string.gauge_caption, averageText),
                    description = stringResource(Res.string.gauge_description, formats.euro(spending.thisMonth), averageText),
                )
            }
        }

        item {
            Panel(Modifier.readable()) {
                StatRow { modifier ->
                    Stat(
                        label = stringResource(Res.string.stat_avg_consumption),
                        value = dashboard.averageConsumption?.let { formats.consumption(it) } ?: dash,
                        hint = dashboard.lastConsumption?.let { stringResource(Res.string.stat_last_consumption, formats.consumption(it)) }
                            ?: stringResource(Res.string.stat_need_two_full),
                        modifier = modifier,
                    )
                    Stat(
                        label = stringResource(Res.string.stat_avg_price),
                        value = dashboard.averagePrice?.let { formats.pricePerLiter(it) } ?: dash,
                        modifier = modifier,
                    )
                }
                Spacer(Modifier.height(16.dp))
                StatRow { modifier ->
                    Stat(
                        label = stringResource(Res.string.stat_cost_per_km),
                        value = dashboard.costPerKm?.let { formats.centsPerKm(it) } ?: dash,
                        modifier = modifier,
                    )
                    Stat(
                        label = stringResource(Res.string.stat_total_fuel),
                        value = formats.euro(dashboard.spending.total),
                        modifier = modifier,
                    )
                }
            }
        }

        val average = dashboard.averageConsumption
        if (average != null && dashboard.segments.size >= 2) {
            item {
                Panel(Modifier.readable()) {
                    SectionLabel(stringResource(Res.string.section_consumption))
                    Spacer(Modifier.height(12.dp))
                    ConsumptionChart(
                        segments = dashboard.segments,
                        average = average,
                        formats = formats,
                        description = stringResource(Res.string.chart_description, formats.consumption(average)),
                    )
                }
            }
        }

        item { SectionLabel(stringResource(Res.string.section_history), Modifier.readable()) }
        items(refuels, key = { it.id }) { refuel ->
            androidx.compose.foundation.layout.Box(Modifier.readable()) {
                RecordCard(
                    date = formats.date(refuel.date),
                    main = formats.euro(refuel.total),
                    side = formats.km(refuel.odometerKm),
                    detail = "${formats.liters(refuel.liters)} · ${formats.pricePerLiter(refuel.pricePerLiter)}",
                    badge = if (refuel.isFullTank) stringResource(Res.string.badge_full) else null,
                    onClick = { onEdit(refuel) },
                    onClickLabel = stringResource(Res.string.edit_refuel_label, formats.date(refuel.date)),
                )
            }
        }
    }
}
