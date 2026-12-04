package com.circulo.android.car

import android.content.Intent
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import android.net.Uri

/**
 * Datos de demostración hasta conectar el repositorio compartido.
 * TODO: leer los círculos y contactos reales desde `shared`.
 */
private val demoCircles = mapOf(
    "Familia" to listOf("Mamá" to "600000001", "Papá" to "600000002"),
    "Los 4" to listOf("Ana" to "600000003", "Luis" to "600000004", "Pablo" to "600000005"),
)

class CirclesCarScreen(carContext: CarContext) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val list = ItemList.Builder()
        demoCircles.forEach { (name, people) ->
            list.addItem(
                Row.Builder()
                    .setTitle(name)
                    .addText("${people.size} personas")
                    .setBrowsable(true)
                    .setOnClickListener { screenManager.push(PeopleCarScreen(carContext, name, people)) }
                    .build(),
            )
        }
        return ListTemplate.Builder()
            .setTitle("Círculos")
            .setHeaderAction(Action.APP_ICON)
            .setSingleList(list.build())
            .build()
    }
}

class PeopleCarScreen(
    carContext: CarContext,
    private val circleName: String,
    private val people: List<Pair<String, String>>,
) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val list = ItemList.Builder()
        people.forEach { (name, phone) ->
            list.addItem(
                Row.Builder()
                    .setTitle(name)
                    .addText("Tocar para llamar")
                    .setOnClickListener { call(phone) }
                    .build(),
            )
        }
        return ListTemplate.Builder()
            .setTitle(circleName)
            .setHeaderAction(Action.BACK)
            .setSingleList(list.build())
            .build()
    }

    private fun call(phone: String) {
        carContext.startCarApp(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
    }
}
