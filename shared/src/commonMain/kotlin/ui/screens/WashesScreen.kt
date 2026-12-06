package com.carcheck.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.carcheck.domain.Garage
import com.carcheck.domain.Wash
import com.carcheck.domain.WashPlace
import com.carcheck.domain.WashType
import com.carcheck.domain.daysSince
import com.carcheck.domain.isBackupDue
import com.carcheck.resources.Res
import com.carcheck.resources.action_add_wash
import com.carcheck.resources.backup_due
import com.carcheck.resources.backup_due_action
import com.carcheck.resources.edit_wash_label
import com.carcheck.resources.empty_washes_message
import com.carcheck.resources.empty_washes_title
import com.carcheck.resources.ic_drop
import com.carcheck.resources.last_wash
import com.carcheck.resources.section_history
import com.carcheck.resources.stat_wash_spending
import com.carcheck.resources.title_washes
import com.carcheck.resources.wash_count
import com.carcheck.resources.wash_place_hand
import com.carcheck.resources.wash_place_self_service
import com.carcheck.resources.wash_place_tunnel
import com.carcheck.resources.wash_type_exterior
import com.carcheck.resources.wash_type_full
import com.carcheck.resources.wash_type_interior
import com.carcheck.ui.LocalFormats
import com.carcheck.ui.components.EmptyState
import com.carcheck.ui.components.NoticeBanner
import com.carcheck.ui.components.Panel
import com.carcheck.ui.components.RecordCard
import com.carcheck.ui.components.SectionLabel
import com.carcheck.ui.components.Stat
import com.carcheck.ui.components.StatRow
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Washes tab: how long since the last wash, what washing costs, and the history. */
@Composable
fun WashesScreen(
    garage: Garage,
    today: LocalDate,
    padding: PaddingValues,
    onAdd: () -> Unit,
    onEdit: (Wash) -> Unit,
    onBackup: () -> Unit,
) {
    val formats = LocalFormats.current
    val washes = remember(garage) { garage.washesNewestFirst }

    ScreenColumn(stringResource(Res.string.title_washes), padding) {
        if (garage.isBackupDue(today)) {
            item { NoticeBanner(stringResource(Res.string.backup_due), stringResource(Res.string.backup_due_action), onBackup) }
        }
        val last = washes.firstOrNull()
        if (last == null) {
            item {
                EmptyState(
                    icon = Res.drawable.ic_drop,
                    title = stringResource(Res.string.empty_washes_title),
                    message = stringResource(Res.string.empty_washes_message),
                    action = stringResource(Res.string.action_add_wash),
                    onAction = onAdd,
                )
            }
            return@ScreenColumn
        }
        item {
            Panel(Modifier.readable()) {
                StatRow { modifier ->
                    Stat(
                        label = stringResource(Res.string.last_wash),
                        value = daysAgoText(daysSince(last.date, today)),
                        hint = washTypeLabel(last.type),
                        modifier = modifier,
                    )
                    Stat(
                        label = stringResource(Res.string.stat_wash_spending),
                        value = formats.euro(washes.sumOf { it.price ?: 0.0 }),
                        hint = pluralStringResource(Res.plurals.wash_count, washes.size, washes.size),
                        modifier = modifier,
                    )
                }
            }
        }
        item { SectionLabel(stringResource(Res.string.section_history), Modifier.readable()) }
        items(washes, key = { it.id }) { wash ->
            Box(Modifier.readable()) {
                RecordCard(
                    date = formats.date(wash.date),
                    main = washTypeLabel(wash.type),
                    side = wash.price?.let { formats.euro(it) },
                    detail = wash.notes,
                    badge = washPlaceLabel(wash.place),
                    onClick = { onEdit(wash) },
                    onClickLabel = stringResource(Res.string.edit_wash_label, formats.date(wash.date)),
                )
            }
        }
    }
}

@Composable
internal fun washTypeLabel(type: WashType): String = stringResource(
    when (type) {
        WashType.Exterior -> Res.string.wash_type_exterior
        WashType.Interior -> Res.string.wash_type_interior
        WashType.Full -> Res.string.wash_type_full
    },
)

@Composable
internal fun washPlaceLabel(place: WashPlace): String = stringResource(
    when (place) {
        WashPlace.Tunnel -> Res.string.wash_place_tunnel
        WashPlace.SelfService -> Res.string.wash_place_self_service
        WashPlace.Hand -> Res.string.wash_place_hand
    },
)
