package com.circulo.data

import com.circulo.domain.CircleInvite
import com.circulo.domain.CircleMember
import com.circulo.domain.CircleSettings
import com.circulo.domain.ContactRequest
import com.circulo.domain.FeedEvent
import com.circulo.domain.PrivacySettings
import com.circulo.domain.PrivateCircle
import com.circulo.domain.SharedCircle
import com.circulo.domain.UserProfile
import kotlinx.coroutines.flow.Flow

/**
 * Acceso a los datos de Círculo, independiente de la plataforma.
 *
 * Hay dos implementaciones: [DemoRepository] (en memoria, para probar la app sin Firebase)
 * y `FirebaseRepository` (Firestore y Auth mediante GitLive).
 */
interface CirculoRepository {
    /** Datos de ejemplo en memoria: la pantalla de acceso ofrece entrar sin cuenta. */
    val isDemo: Boolean get() = false

    /** Uid del usuario con sesión iniciada, o `null`. */
    val currentUid: Flow<String?>

    suspend fun signIn(email: String, password: String)
    suspend fun signUp(email: String, password: String)
    suspend fun resetPassword(email: String)
    suspend fun signOut()

    /** Mi perfil completo (solo lo leo yo). */
    fun myProfile(): Flow<UserProfile?>
    suspend fun saveProfile(profile: UserProfile)

    /** Perfiles de mis contactos, ya filtrados por lo que cada uno me deja ver. */
    fun contacts(): Flow<List<UserProfile>>
    suspend fun sendContactRequest(shareCode: String): String
    fun incomingRequests(): Flow<List<ContactRequest>>
    suspend fun acceptRequest(request: ContactRequest)
    suspend fun rejectRequest(request: ContactRequest)
    suspend fun removeContact(uid: String)

    fun privacy(): Flow<PrivacySettings>
    suspend fun savePrivacy(settings: PrivacySettings)

    fun privateCircles(): Flow<List<PrivateCircle>>
    suspend fun savePrivateCircle(circle: PrivateCircle)
    suspend fun deletePrivateCircle(id: String)

    fun sharedCircles(): Flow<List<SharedCircle>>
    fun circleSettings(): Flow<Map<String, CircleSettings>>
    fun circleMembers(circleId: String): Flow<List<CircleMember>>
    fun circleInvites(): Flow<List<CircleInvite>>
    suspend fun createSharedCircle(name: String, categories: List<String>, invite: List<String>): String
    suspend fun inviteToCircle(circleId: String, uids: List<String>)
    suspend fun acceptCircleInvite(invite: CircleInvite, categories: List<String>)
    suspend fun rejectCircleInvite(invite: CircleInvite)

    /** Nombre e id del círculo de un código, para enseñarlo antes de unirse. */
    suspend fun previewCircleCode(code: String): CirclePreview

    suspend fun joinCircleByCode(code: String, categories: List<String>)
    suspend fun renameCircle(circleId: String, name: String, photo: String)
    suspend fun saveCircleSettings(settings: CircleSettings)
    suspend fun leaveCircle(circleId: String)

    /**
     * Vuelve a publicar cada categoría con sus lectores según los círculos y excepciones actuales.
     * Solo escribe lo que cambia, así que se puede llamar a menudo.
     */
    suspend fun syncSharing() = Unit

    /** Novedades que puedo leer, de la más reciente a la más antigua. */
    fun feed(): Flow<List<FeedEvent>>

    /**
     * Agenda de ejemplo para cuando no hay permiso para leer la del móvil. Solo la usa el modo
     * demo, para que se vea cómo convive la agenda con Círculo.
     */
    val sampleDeviceContacts: List<DeviceContact> get() = emptyList()
}

data class CirclePreview(val circleId: String, val name: String, val code: String)
