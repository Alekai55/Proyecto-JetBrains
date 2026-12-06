package com.circulo.android.circles

import com.circulo.data.CirculoRepository
import com.circulo.domain.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Un círculo fuera de la app (coche, widget): nombre y las personas a las que se puede llamar. */
data class CallableCircle(val id: String, val name: String, val isShared: Boolean, val people: List<UserProfile>)

/**
 * Círculos compartidos activos y privados con los miembros que son mis contactos y me dejan ver
 * su teléfono. Los círculos sin nadie a quien llamar no se muestran. `null` sin sesión.
 */
fun callableCircles(repository: CirculoRepository): Flow<List<CallableCircle>?> = combine(
    repository.currentUid,
    repository.contacts(),
    repository.privateCircles(),
    repository.sharedCircles(),
    repository.circleSettings(),
) { uid, contacts, privateCircles, sharedCircles, settings ->
    if (uid == null) return@combine null
    val callable = contacts.filter { it.phone.isNotBlank() }.associateBy { it.uid }
    val shared = sharedCircles.filter { it.activated }.map { circle ->
        CallableCircle(
            circle.id,
            circle.displayName(settings[circle.id]),
            isShared = true,
            people = circle.memberIds.mapNotNull(callable::get),
        )
    }
    val private = privateCircles.map { circle ->
        CallableCircle(circle.id, circle.name, isShared = false, people = circle.memberIds.mapNotNull(callable::get))
    }
    (shared + private).filter { it.people.isNotEmpty() }
}

/** Solo dígitos y `+`, para `tel:`. */
fun dialNumber(phone: String): String = phone.filter { it.isDigit() || it == '+' }
