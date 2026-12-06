package com.circulo.android.car

import android.content.Intent
import android.net.Uri
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.Header
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.lifecycle.lifecycleScope
import com.circulo.android.BuildConfig
import com.circulo.android.circles.CallableCircle
import com.circulo.android.circles.callableCircles
import com.circulo.android.circles.dialNumber
import com.circulo.data.CirculoRepository
import com.circulo.data.Repositories
import com.circulo.ui.util.peopleCount
import kotlinx.coroutines.launch

/** Pantalla principal en el coche: la lista de círculos. */
class CirclesCarScreen(carContext: CarContext, private val repository: CirculoRepository = Repositories.get(BuildConfig.USE_FIREBASE)) :
    Screen(carContext) {
    /** `null` mientras no hay sesión iniciada en el móvil. */
    private var circles: List<CallableCircle>? = emptyList()
    private var loaded = false

    init {
        lifecycleScope.launch {
            callableCircles(repository).collect {
                circles = it
                loaded = true
                invalidate()
            }
        }
    }

    override fun onGetTemplate(): Template {
        val current = circles
        if (current == null) {
            return MessageTemplate.Builder("Abre Círculo en el móvil e inicia sesión para ver tus círculos aquí.")
                .setHeader(Header.Builder().setTitle("Círculo").setStartHeaderAction(Action.APP_ICON).build())
                .build()
        }
        val header = Header.Builder().setTitle("Círculos").setStartHeaderAction(Action.APP_ICON).build()
        if (!loaded) return ListTemplate.Builder().setHeader(header).setLoading(true).build()
        val list = ItemList.Builder().setNoItemsMessage("Ningún círculo tiene personas con teléfono")
        current.forEach { circle ->
            list.addItem(
                Row.Builder()
                    .setTitle(circle.name)
                    .addText("${if (circle.isShared) "Compartido" else "Privado"} · ${peopleCount(circle.people.size)}")
                    .setBrowsable(true)
                    .setOnClickListener { screenManager.push(PeopleCarScreen(carContext, circle)) }
                    .build(),
            )
        }
        return ListTemplate.Builder().setHeader(header).setSingleList(list.build()).build()
    }
}

/** Personas de un círculo: tocar una abre el marcador del coche con su número. */
class PeopleCarScreen(carContext: CarContext, private val circle: CallableCircle) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val list = ItemList.Builder()
        circle.people.forEach { person ->
            list.addItem(
                Row.Builder()
                    .setTitle(person.displayName)
                    .addText(person.status.ifBlank { "Tocar para llamar" })
                    .setOnClickListener { call(person.phone) }
                    .build(),
            )
        }
        return ListTemplate.Builder()
            .setHeader(Header.Builder().setTitle(circle.name).setStartHeaderAction(Action.BACK).build())
            .setSingleList(list.build())
            .build()
    }

    private fun call(phone: String) {
        carContext.startCarApp(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${dialNumber(phone)}")))
    }
}
