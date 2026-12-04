package com.circulo.ui.util

import dev.gitlive.firebase.FirebaseNetworkException
import dev.gitlive.firebase.FirebaseTooManyRequestsException
import dev.gitlive.firebase.auth.FirebaseAuthEmailException
import dev.gitlive.firebase.auth.FirebaseAuthInvalidCredentialsException
import dev.gitlive.firebase.auth.FirebaseAuthInvalidUserException
import dev.gitlive.firebase.auth.FirebaseAuthRecentLoginRequiredException
import dev.gitlive.firebase.auth.FirebaseAuthUserCollisionException
import dev.gitlive.firebase.auth.FirebaseAuthWeakPasswordException
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.FirestoreExceptionCode
import dev.gitlive.firebase.firestore.code
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException

/** Mensaje genérico cuando el fallo no tiene una explicación útil para la persona. */
const val GENERIC_ERROR = "Algo ha fallado. Inténtalo de nuevo."

/**
 * Convierte un fallo en una frase para la persona. Los errores de Firebase llegan en inglés y
 * con detalles internos, así que nunca se enseñan tal cual. Los de la propia app
 * (`require`/`check`/`error`) ya están escritos para mostrarse. `null` si no hay que avisar.
 */
fun friendlyError(error: Throwable): String? = when (error) {
    is CancellationException -> null
    is FirebaseAuthWeakPasswordException -> "La contraseña es demasiado débil: usa al menos 6 caracteres."
    is FirebaseAuthUserCollisionException -> "Ya hay una cuenta con ese correo. Prueba a entrar."
    is FirebaseAuthInvalidUserException -> "No hay ninguna cuenta con ese correo."
    is FirebaseAuthInvalidCredentialsException -> "El correo o la contraseña no son correctos."
    is FirebaseAuthEmailException -> "No hemos podido enviar el correo. Revisa la dirección."
    is FirebaseAuthRecentLoginRequiredException -> "Por seguridad, vuelve a entrar e inténtalo otra vez."
    is FirebaseTooManyRequestsException -> "Demasiados intentos seguidos. Espera un poco."
    is FirebaseNetworkException -> "Sin conexión. Revisa tu internet."
    is FirebaseFirestoreException -> firestoreError(error.code)
    is SerializationException -> GENERIC_ERROR
    is IllegalArgumentException, is IllegalStateException -> error.message?.takeIf(String::isNotBlank) ?: GENERIC_ERROR
    else -> GENERIC_ERROR
}

private fun firestoreError(code: FirestoreExceptionCode): String = when (code) {
    FirestoreExceptionCode.PERMISSION_DENIED -> "No tienes permiso para hacer esto."
    FirestoreExceptionCode.UNAVAILABLE, FirestoreExceptionCode.DEADLINE_EXCEEDED -> "Sin conexión. Revisa tu internet."
    FirestoreExceptionCode.NOT_FOUND -> "Ya no existe."
    else -> GENERIC_ERROR
}
