package com.carcheck.android.car

import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.Header
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.lifecycle.lifecycleScope
import com.carcheck.android.R
import com.carcheck.data.GarageRepository
import com.carcheck.data.today
import com.carcheck.domain.Garage
import com.carcheck.domain.Wash
import com.carcheck.domain.WashPlace
import com.carcheck.domain.WashType
import com.carcheck.domain.dashboard
import com.carcheck.ui.format.Formats
import kotlinx.coroutines.launch
import java.util.Locale

/** Formats shared with the phone UI, in the language of the car's system. */
internal fun carFormats(): Formats = Formats.forLanguage(Locale.getDefault().language)

/**
 * Main car screen: the figures that matter while driving, read-only, plus the two actions that
 * make sense at a stop (see the refuel history, log a wash).
 */
class DashboardCarScreen(carContext: CarContext, private val repository: GarageRepository) : Screen(carContext) {
    private var garage: Garage? = null

    init {
        lifecycleScope.launch {
            repository.garage.collect {
                garage = it
                invalidate()
            }
        }
    }

    override fun onGetTemplate(): Template {
        val header = Header.Builder().setTitle(carContext.getString(R.string.app_name)).setStartHeaderAction(Action.APP_ICON).build()
        val current = garage ?: return ListTemplate.Builder().setHeader(header).setLoading(true).build()
        val list = ItemList.Builder()
        dashboardRows(current).forEach { (title, text) -> list.addItem(Row.Builder().setTitle(title).addText(text).build()) }
        list.addItem(
            Row.Builder()
                .setTitle(carContext.getString(R.string.car_refuels))
                .setBrowsable(true)
                .setOnClickListener { screenManager.push(RefuelsCarScreen(carContext, repository)) }
                .build(),
        )
        list.addItem(
            Row.Builder()
                .setTitle(carContext.getString(R.string.car_log_wash))
                .setBrowsable(true)
                .setOnClickListener { screenManager.push(WashTypeCarScreen(carContext, repository)) }
                .build(),
        )
        return ListTemplate.Builder().setHeader(header).setSingleList(list.build()).build()
    }

    /** Title and text of each summary row. Internal so the tests can check the wording. */
    internal fun dashboardRows(garage: Garage): List<Pair<String, String>> {
        val formats = carFormats()
        val today = today()
        val dashboard = garage.dashboard(today)
        val none = carContext.getString(R.string.car_no_data)
        val consumption = dashboard.averageConsumption?.let { average ->
            val last = dashboard.lastConsumption?.let { carContext.getString(R.string.car_last_tank, formats.consumption(it)) }
            listOfNotNull(formats.consumption(average), last).joinToString(" · ")
        } ?: none
        val month = carContext.getString(
            R.string.car_month_text,
            formats.euro(dashboard.spending.thisMonth),
            dashboard.spending.monthlyAverage?.let { formats.euro(it) } ?: "—",
        )
        val lastRefuel = dashboard.lastRefuel?.let { "${formats.date(it.date)} · ${formats.km(it.odometerKm)}" } ?: none
        val lastWash = dashboard.daysSinceLastWash?.let { days ->
            when (days) {
                0 -> carContext.getString(R.string.car_today)
                1 -> carContext.getString(R.string.car_yesterday)
                else -> carContext.resources.getQuantityString(R.plurals.car_days_ago, days, days)
            }
        } ?: none
        return listOf(
            carContext.getString(R.string.car_consumption) to consumption,
            carContext.getString(R.string.car_this_month) to month,
            carContext.getString(R.string.car_last_refuel) to lastRefuel,
            carContext.getString(R.string.car_last_wash) to lastWash,
        )
    }
}

/** The latest refuels, newest first. */
class RefuelsCarScreen(carContext: CarContext, private val repository: GarageRepository) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val formats = carFormats()
        val list = ItemList.Builder().setNoItemsMessage(carContext.getString(R.string.car_no_refuels))
        repository.garage.value?.refuelsNewestFirst?.take(MAX_ROWS)?.forEach { refuel ->
            list.addItem(
                Row.Builder()
                    .setTitle("${formats.date(refuel.date)} · ${formats.euro(refuel.total)}")
                    .addText(
                        "${formats.liters(
                            refuel.liters,
                        )} · ${formats.pricePerLiter(refuel.pricePerLiter)} · ${formats.km(refuel.odometerKm)}",
                    )
                    .build(),
            )
        }
        return ListTemplate.Builder()
            .setHeader(Header.Builder().setTitle(carContext.getString(R.string.car_refuels)).setStartHeaderAction(Action.BACK).build())
            .setSingleList(list.build())
            .build()
    }

    private companion object {
        /** Car hosts limit list length; the phone has the full history. */
        const val MAX_ROWS = 6
    }
}

/** "I washed the car", step 1: what kind of wash. */
class WashTypeCarScreen(carContext: CarContext, private val repository: GarageRepository) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val list = ItemList.Builder()
        WashType.entries.forEach { type ->
            list.addItem(
                Row.Builder()
                    .setTitle(carContext.getString(type.label))
                    .setBrowsable(true)
                    .setOnClickListener { screenManager.push(WashPlaceCarScreen(carContext, repository, type)) }
                    .build(),
            )
        }
        return ListTemplate.Builder()
            .setHeader(Header.Builder().setTitle(carContext.getString(R.string.car_log_wash)).setStartHeaderAction(Action.BACK).build())
            .setSingleList(list.build())
            .build()
    }
}

/** "I washed the car", step 2: where. Saves a wash dated today and goes back to the dashboard. */
class WashPlaceCarScreen(carContext: CarContext, private val repository: GarageRepository, private val type: WashType) :
    Screen(carContext) {
    override fun onGetTemplate(): Template {
        val list = ItemList.Builder()
        WashPlace.entries.forEach { place ->
            list.addItem(Row.Builder().setTitle(carContext.getString(place.label)).setOnClickListener { save(place) }.build())
        }
        return ListTemplate.Builder()
            .setHeader(Header.Builder().setTitle(carContext.getString(type.label)).setStartHeaderAction(Action.BACK).build())
            .setSingleList(list.build())
            .build()
    }

    private fun save(place: WashPlace) {
        lifecycleScope.launch {
            repository.saveWash(Wash(date = today(), type = type, place = place))
            CarToast.makeText(carContext, R.string.car_wash_saved, CarToast.LENGTH_SHORT).show()
            screenManager.popToRoot()
        }
    }
}

private val WashType.label: Int
    get() = when (this) {
        WashType.Exterior -> R.string.car_wash_exterior
        WashType.Interior -> R.string.car_wash_interior
        WashType.Full -> R.string.car_wash_full
    }

private val WashPlace.label: Int
    get() = when (this) {
        WashPlace.Tunnel -> R.string.car_place_tunnel
        WashPlace.SelfService -> R.string.car_place_self_service
        WashPlace.Hand -> R.string.car_place_hand
    }
