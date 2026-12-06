package com.carcheck.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.carcheck.domain.BackupError
import com.carcheck.domain.FormError
import com.carcheck.resources.Res
import com.carcheck.resources.backup_error_lists
import com.carcheck.resources.backup_error_not_car_check
import com.carcheck.resources.backup_error_not_json
import com.carcheck.resources.backup_error_refuel
import com.carcheck.resources.backup_error_vehicle
import com.carcheck.resources.backup_error_version
import com.carcheck.resources.backup_error_wash
import com.carcheck.resources.days_ago
import com.carcheck.resources.days_today
import com.carcheck.resources.days_yesterday
import com.carcheck.resources.error_future_date
import com.carcheck.resources.error_km_invalid
import com.carcheck.resources.error_liters_missing
import com.carcheck.resources.error_liters_too_high
import com.carcheck.resources.error_model_missing
import com.carcheck.resources.error_odometer_missing
import com.carcheck.resources.error_plate_missing
import com.carcheck.resources.error_price_looks_like_total
import com.carcheck.resources.error_price_missing
import com.carcheck.resources.error_wash_price_invalid
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** A tab's scrolling column: large title on top, readable width on tablets and desktop. */
@Composable
internal fun ScreenColumn(title: String, padding: PaddingValues, content: LazyListScope.() -> Unit) {
    val direction = LocalLayoutDirection.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = padding.calculateStartPadding(direction) + 16.dp,
            end = padding.calculateEndPadding(direction) + 16.dp,
            top = padding.calculateTopPadding() + 16.dp,
            bottom = padding.calculateBottomPadding() + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Text(
                title,
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.widthIn(max = MAX_WIDTH).padding(top = 24.dp, bottom = 4.dp).semantics { heading() }.fillMaxWidth(),
            )
        }
        content()
    }
}

/** Content wider than this looks lost on a desktop window. */
internal val MAX_WIDTH = 640.dp

internal fun Modifier.readable(): Modifier = widthIn(max = MAX_WIDTH).fillMaxWidth()

@Composable
internal fun daysAgoText(days: Int): String = when {
    days <= 0 -> stringResource(Res.string.days_today)
    days == 1 -> stringResource(Res.string.days_yesterday)
    else -> pluralStringResource(Res.plurals.days_ago, days, days)
}

@Composable
internal fun FormError.message(): String = stringResource(
    when (this) {
        FormError.FutureDate -> Res.string.error_future_date
        FormError.LitersMissing -> Res.string.error_liters_missing
        FormError.LitersTooHigh -> Res.string.error_liters_too_high
        FormError.PriceMissing -> Res.string.error_price_missing
        FormError.PriceLooksLikeTotal -> Res.string.error_price_looks_like_total
        FormError.OdometerMissing -> Res.string.error_odometer_missing
        FormError.WashPriceInvalid -> Res.string.error_wash_price_invalid
        FormError.ModelMissing -> Res.string.error_model_missing
        FormError.PlateMissing -> Res.string.error_plate_missing
        FormError.KmInvalid -> Res.string.error_km_invalid
    },
)

internal suspend fun BackupError.message(): String = when (this) {
    BackupError.NotJson -> getString(Res.string.backup_error_not_json)
    BackupError.NotCarCheck -> getString(Res.string.backup_error_not_car_check)
    BackupError.UnsupportedVersion -> getString(Res.string.backup_error_version)
    BackupError.InvalidVehicle -> getString(Res.string.backup_error_vehicle)
    BackupError.MissingLists -> getString(Res.string.backup_error_lists)
    is BackupError.InvalidRefuel -> getString(Res.string.backup_error_refuel, number)
    is BackupError.InvalidWash -> getString(Res.string.backup_error_wash, number)
}
