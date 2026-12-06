package com.circulo.data

import com.circulo.domain.Category
import com.circulo.domain.CircleInvite
import com.circulo.domain.CircleMember
import com.circulo.domain.CircleSettings
import com.circulo.domain.ContactRequest
import com.circulo.domain.FeedEvent
import com.circulo.domain.MediaItem
import com.circulo.domain.MediaType
import com.circulo.domain.Pet
import com.circulo.domain.PrivacySettings
import com.circulo.domain.PrivateCircle
import com.circulo.domain.Relationship
import com.circulo.domain.SharedCircle
import com.circulo.domain.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Repositorio en memoria con datos de ejemplo. Permite probar toda la app sin configurar
 * Firebase (por ejemplo, el jurado del concurso o los tests de interfaz).
 */
@OptIn(ExperimentalTime::class)
class DemoRepository : CirculoRepository {
    override val isDemo: Boolean = true

    private val uid = MutableStateFlow<String?>(null)
    private val me = MutableStateFlow(DemoData.me)
    private val people = MutableStateFlow(DemoData.contacts)
    private val requests = MutableStateFlow(DemoData.requests)
    private val privacySettings = MutableStateFlow(PrivacySettings())
    private val circles = MutableStateFlow(DemoData.privateCircles)
    private val shared = MutableStateFlow(DemoData.sharedCircles)
    private val settings = MutableStateFlow(DemoData.circleSettings)
    private val invites = MutableStateFlow(DemoData.invites)
    private val events = MutableStateFlow(DemoData.feed)

    override val currentUid: Flow<String?> = uid

    override suspend fun signIn(email: String, password: String) {
        require(email.isNotBlank() && password.isNotBlank()) { "Escribe tu correo y tu contraseña" }
        uid.value = DemoData.ME
    }

    override suspend fun signUp(email: String, password: String) = signIn(email, password)

    override suspend fun resetPassword(email: String) = Unit

    override suspend fun signOut() {
        uid.value = null
    }

    override fun myProfile(): Flow<UserProfile?> = me

    override suspend fun saveProfile(profile: UserProfile) {
        me.value = profile.copy(uid = DemoData.ME, updatedAt = now())
    }

    override fun contacts(): Flow<List<UserProfile>> = people.map { list -> list.sortedBy { it.displayName } }

    override suspend fun sendContactRequest(shareCode: String): String {
        val code = shareCode.trim().uppercase()
        require(code.length == SHARE_CODE_LENGTH) { "El código tiene $SHARE_CODE_LENGTH letras" }
        return "Solicitud enviada"
    }

    override fun incomingRequests(): Flow<List<ContactRequest>> = requests

    override suspend fun acceptRequest(request: ContactRequest) {
        requests.update { it - request }
        people.update { it + UserProfile(uid = request.fromUid, firstName = request.fromName) }
    }

    override suspend fun rejectRequest(request: ContactRequest) {
        requests.update { it - request }
    }

    override suspend fun removeContact(uid: String) {
        people.update { list -> list.filterNot { it.uid == uid } }
        circles.update { list -> list.map { it.copy(memberIds = it.memberIds - uid) } }
    }

    override fun privacy(): Flow<PrivacySettings> = privacySettings

    override suspend fun savePrivacy(settings: PrivacySettings) {
        privacySettings.value = settings
    }

    override fun privateCircles(): Flow<List<PrivateCircle>> = circles

    override suspend fun savePrivateCircle(circle: PrivateCircle) {
        val saved = circle.copy(id = circle.id.ifBlank { "p${now()}" })
        circles.update { list -> list.filterNot { it.id == saved.id } + saved }
    }

    override suspend fun deletePrivateCircle(id: String) {
        circles.update { list -> list.filterNot { it.id == id } }
    }

    override fun sharedCircles(): Flow<List<SharedCircle>> = shared

    override fun circleSettings(): Flow<Map<String, CircleSettings>> = settings

    override fun circleMembers(circleId: String): Flow<List<CircleMember>> = shared.map { list ->
        val ids = list.firstOrNull { it.id == circleId }?.memberIds.orEmpty()
        ids.map { id ->
            val person = if (id == DemoData.ME) me.value else people.value.firstOrNull { it.uid == id }
            CircleMember(uid = id, firstName = person?.firstName ?: "Alguien", photo = person?.photo.orEmpty())
        }
    }

    override fun circleInvites(): Flow<List<CircleInvite>> = invites

    override suspend fun createSharedCircle(name: String, categories: List<String>, invite: List<String>): String {
        val id = "s${now()}"
        shared.update {
            it + SharedCircle(id = id, name = name, memberIds = listOf(DemoData.ME), createdBy = DemoData.ME, code = "DEMO42")
        }
        settings.update { it + (id to CircleSettings(id, categories = categories)) }
        inviteToCircle(id, invite)
        return id
    }

    override suspend fun inviteToCircle(circleId: String, uids: List<String>) {
        // En la demo, los invitados aceptan al momento.
        shared.update { list ->
            list.map { circle ->
                if (circle.id != circleId) return@map circle
                val members = (circle.memberIds + uids).distinct()
                circle.copy(memberIds = members, activated = circle.activated || members.size >= SharedCircle.MIN_MEMBERS)
            }
        }
    }

    override suspend fun acceptCircleInvite(invite: CircleInvite, categories: List<String>) {
        invites.update { it - invite }
        shared.update {
            it + SharedCircle(
                id = invite.circleId,
                name = invite.circleName,
                memberIds = listOf(invite.fromUid, DemoData.ME, "lucia"),
                activated = true,
            )
        }
        settings.update { it + (invite.circleId to CircleSettings(invite.circleId, categories = categories)) }
    }

    override suspend fun rejectCircleInvite(invite: CircleInvite) {
        invites.update { it - invite }
    }

    override suspend fun previewCircleCode(code: String): CirclePreview {
        val normalized = code.trim().uppercase()
        require(normalized.length == SHARE_CODE_LENGTH) { "El código tiene $SHARE_CODE_LENGTH caracteres" }
        return CirclePreview(circleId = "demo-$normalized", name = "Círculo $normalized", code = normalized)
    }

    override suspend fun joinCircleByCode(code: String, categories: List<String>) {
        require(code.isNotBlank()) { "Escribe el código del círculo" }
        createSharedCircle("Círculo $code", categories, emptyList())
    }

    override suspend fun renameCircle(circleId: String, name: String, photo: String) {
        shared.update { list -> list.map { if (it.id == circleId) it.copy(name = name, photo = photo) else it } }
    }

    override suspend fun saveCircleSettings(settings: CircleSettings) {
        this.settings.update { it + (settings.circleId to settings) }
    }

    override suspend fun leaveCircle(circleId: String) {
        shared.update { list -> list.filterNot { it.id == circleId } }
        settings.update { it - circleId }
    }

    override fun feed(): Flow<List<FeedEvent>> = events.map { list -> list.sortedByDescending { it.at } }

    override val sampleDeviceContacts: List<DeviceContact> = DemoData.deviceContacts

    private fun now(): Long = Clock.System.now().toEpochMilliseconds()

    private companion object {
        const val SHARE_CODE_LENGTH = 6
    }
}

/** Personas y círculos de ejemplo. */
internal object DemoData {
    const val ME = "me"
    private const val HOUR = 3_600_000L
    private const val BASE_TIME = 1_796_400_000_000L

    val me = UserProfile(
        uid = ME,
        firstName = "Alex",
        lastName = "Martín",
        phone = "600 111 222",
        email = "alex@example.com",
        status = "Preparando el concurso",
        birthday = "2004-03-14",
        job = "Estudiante de DAM",
        hobbies = listOf("Escalada", "Cine coreano"),
        shareCode = "ALX7QP",
    )

    val contacts = listOf(
        UserProfile(
            uid = "ana",
            firstName = "Ana",
            lastName = "Ruiz",
            phone = "600 000 003",
            status = "En Asturias",
            birthday = "2003-12-09",
            pets = listOf(Pet("Kiwi", "Gato")),
        ),
        UserProfile(
            uid = "luis",
            firstName = "Luis",
            lastName = "Gómez",
            phone = "600 000 004",
            job = "Diseñador",
            workSchedule = "L-V 9:00-17:00",
        ),
        UserProfile(
            uid = "pablo",
            firstName = "Pablo",
            lastName = "Sanz",
            alias = "Pablete",
            phone = "600 000 005",
            relationship = Relationship.PARTNERED,
            partnerName = "Irene",
        ),
        UserProfile(
            uid = "mama", firstName = "Carmen", lastName = "Martín", alias = "Mamá", phone = "600 000 001",
            email = "carmen.martin@example.com", birthday = "1972-05-21", homeAddress = "Calle Mayor 12, Oviedo",
            job = "Enfermera", workSchedule = "Turno de mañana", pets = listOf(Pet("Toby", "Perro")),
            hobbies = listOf("Jardinería", "Novela negra"), foodNotes = "Sin gluten",
        ),
        UserProfile(
            uid = "lucia", firstName = "Lucía", lastName = "Navarro", phone = "600 000 006", status = "Exámenes",
            email = "lucia.navarro@example.com", birthday = "2004-12-19", job = "Estudiante de DAM",
            hobbies = listOf("Fotografía", "Pádel"), giftIdeas = "Libros de diseño", pets = listOf(Pet("Nube", "Conejo")),
        ),
    )

    /** Agenda del móvil de ejemplo: Ana ya está en Círculo y no se repite. */
    val deviceContacts = listOf(
        DeviceContact("d1", "Ana Ruiz", phones = listOf("+34 600 000 003")),
        DeviceContact("d2", "Dentista Clínica Sur", phones = listOf("985 123 456")),
        DeviceContact("d3", "Elena Prieto", phones = listOf("+34 622 333 444"), emails = listOf("elena@example.com")),
        DeviceContact("d4", "Jorge Fontanero", phones = listOf("611 555 777")),
        DeviceContact("d5", "Tía Rosa", phones = listOf("+34 655 101 202")),
    )

    val privateCircles = listOf(
        PrivateCircle(id = "family", name = "Familia", memberIds = listOf("mama")),
        PrivateCircle(
            id = "work",
            name = "Trabajo",
            memberIds = listOf("luis"),
            categories = listOf(Category.CONTACT.id, Category.WORK.id, Category.BIRTHDAY.id),
        ),
    )

    val sharedCircles = listOf(
        SharedCircle(
            id = "los4",
            name = "Los 4",
            memberIds = listOf(ME, "ana", "luis", "pablo"),
            createdBy = "ana",
            activated = true,
            code = "LOS4XY",
        ),
    )

    val circleSettings = mapOf(
        "los4" to CircleSettings("los4", categories = Category.allIds - Category.HOME.id),
    )

    val invites = listOf(
        CircleInvite(id = "dam_me", circleId = "dam", circleName = "Clase DAM", fromUid = "lucia", fromName = "Lucía", toUid = ME),
    )

    val requests = listOf(
        ContactRequest(id = "req1", fromUid = "marcos", toUid = ME, fromName = "Marcos"),
    )

    val feed = listOf(
        FeedEvent(id = "e1", ownerUid = "ana", ownerName = "Ana", text = "ha cambiado su estado: En Asturias", at = BASE_TIME),
        FeedEvent(
            id = "e2",
            ownerUid = "luis",
            ownerName = "Luis",
            kind = FeedEvent.Kind.MEDIA,
            media = MediaItem("Severance", MediaType.SERIES, rating = 5, day = "2026-12-03"),
            at = BASE_TIME - 5 * HOUR,
        ),
        FeedEvent(id = "e3", ownerUid = "pablo", ownerName = "Pablete", text = "tiene nuevo trabajo", at = BASE_TIME - 30 * HOUR),
    )
}
