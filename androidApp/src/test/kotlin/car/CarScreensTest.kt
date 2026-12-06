package com.circulo.android.car

import android.content.Intent
import android.os.Looper
import androidx.car.app.OnDoneCallback
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.OnClickDelegate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.serialization.Bundleable
import androidx.car.app.testing.ScreenController
import androidx.car.app.testing.TestCarContext
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import com.circulo.android.circles.callableCircles
import com.circulo.data.DemoRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Pantallas de Android Auto con el host de pruebas de `androidx.car.app` y los datos demo. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CarScreensTest {
    private lateinit var carContext: TestCarContext

    @Before
    fun setUp() {
        carContext = TestCarContext.createCarContext(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun withoutSessionAsksToSignInOnThePhone() = runTest {
        assertNull(callableCircles(DemoRepository()).first())
    }

    @Test
    fun circlesListOnlyPeopleICanCall() = runTest {
        val repository = DemoRepository().apply { signIn("demo@example.com", "demo") }
        val circles = callableCircles(repository).first().orEmpty()

        assertEquals(listOf("Los 4", "Familia", "Trabajo"), circles.map { it.name })
        assertEquals(listOf(true, false, false), circles.map { it.isShared })
        assertEquals(listOf("ana", "luis", "pablo"), circles.first().people.map { it.uid })
        assertTrue(circles.all { circle -> circle.people.all { it.phone.isNotBlank() } })
    }

    @Test
    fun mainScreenShowsTheCircles() {
        val repository = DemoRepository().apply { runTest { signIn("demo@example.com", "demo") } }
        val screen = CirclesCarScreen(carContext, repository)
        ScreenController(screen).moveToState(Lifecycle.State.RESUMED)
        shadowOf(Looper.getMainLooper()).idle()

        val rows = rowsOf(screen.onGetTemplate())
        assertEquals(listOf("Los 4", "Familia", "Trabajo"), rows.map { it.title.toString() })
        assertEquals("Compartido · 3 personas", rows.first().texts.first().toString())
    }

    @Test
    fun tappingSomeoneOpensTheDialer() {
        val repository = DemoRepository().apply { runTest { signIn("demo@example.com", "demo") } }
        val family = runTestFirst { callableCircles(repository).first().orEmpty() }.first { it.name == "Familia" }
        val screen = PeopleCarScreen(carContext, family)
        ScreenController(screen).moveToState(Lifecycle.State.RESUMED)

        val rows = rowsOf(screen.onGetTemplate())
        assertEquals(listOf("Mamá", "Papá", "Hugo"), rows.map { it.title.toString() })
        rows.first().onClickDelegate!!.click()

        val intent = carContext.startCarAppIntents.single()
        assertEquals(Intent.ACTION_DIAL, intent.action)
        assertEquals("tel:600000001", intent.data.toString())
    }

    @Test
    fun withoutSessionTheCarShowsAMessage() {
        val screen = CirclesCarScreen(carContext, DemoRepository())
        ScreenController(screen).moveToState(Lifecycle.State.RESUMED)
        shadowOf(Looper.getMainLooper()).idle()

        assertTrue(screen.onGetTemplate() is MessageTemplate)
    }

    private fun rowsOf(template: Template): List<Row> = (template as ListTemplate).singleList!!.items.map { it as Row }

    private fun OnClickDelegate.click() = sendClick(
        object : OnDoneCallback {
            override fun onSuccess(response: Bundleable?) = Unit

            override fun onFailure(response: Bundleable) = Unit
        },
    )

    private fun <T> runTestFirst(block: suspend () -> T): T {
        var result: T? = null
        runTest { result = block() }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }
}
