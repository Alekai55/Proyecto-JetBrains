package com.carcheck.android.car

import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.testing.TestCarContext
import androidx.test.core.app.ApplicationProvider
import com.carcheck.data.GarageRepository
import com.carcheck.data.InMemoryTextStore
import com.carcheck.data.SampleData
import com.carcheck.data.today
import com.carcheck.domain.Garage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Android Auto screens, rendered with the test host of `androidx.car.app`. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CarScreensTest {
    private lateinit var carContext: TestCarContext
    private val repository = GarageRepository(InMemoryTextStore(), CoroutineScope(Dispatchers.Unconfined))

    @Before
    fun setUp() {
        carContext = TestCarContext.createCarContext(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun emptyGarageSaysThereIsNoDataYet() {
        val rows = DashboardCarScreen(carContext, repository).dashboardRows(Garage())
        assertEquals(listOf("Average consumption", "Fuel this month", "Last refuel", "Last wash"), rows.map { it.first })
        assertEquals("No data yet", rows.first().second)
    }

    @Test
    fun sampleDataShowsConsumptionAndLastWash() {
        val rows = DashboardCarScreen(carContext, repository).dashboardRows(SampleData.garage(today())).toMap()
        assertTrue(rows.getValue("Average consumption").contains("L/100"))
        assertEquals("9 days ago", rows.getValue("Last wash"))
    }

    @Test
    fun washFlowOffersEveryType() {
        val template = WashTypeCarScreen(carContext, repository).onGetTemplate() as ListTemplate
        val titles = template.singleList!!.items.map { (it as Row).title.toString() }
        assertEquals(listOf("Exterior", "Interior", "Full"), titles)
    }
}
