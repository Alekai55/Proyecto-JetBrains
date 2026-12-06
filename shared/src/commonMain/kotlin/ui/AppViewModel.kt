package com.circulo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.circulo.data.AppSettings
import com.circulo.data.CirclePreview
import com.circulo.data.CirculoRepository
import com.circulo.data.DeviceContact
import com.circulo.data.ProfileCache
import com.circulo.data.SettingsStore
import com.circulo.data.agendaNotInCirculo
import com.circulo.domain.Category
import com.circulo.domain.CircleInvite
import com.circulo.domain.CircleMember
import com.circulo.domain.CircleSettings
import com.circulo.domain.ContactRequest
import com.circulo.domain.FeedEvent
import com.circulo.domain.MediaItem
import com.circulo.domain.MediaType
import com.circulo.domain.PrivacyResolver
import com.circulo.domain.PrivacySettings
import com.circulo.domain.PrivateCircle
import com.circulo.domain.SharedCircle
import com.circulo.domain.UserProfile
import com.circulo.domain.privacyCircles
import com.circulo.ui.util.Dates
import com.circulo.ui.util.friendlyError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AuthState {
    data object Loading : AuthState
    data object SignedOut : AuthState
    data object NeedsProfile : AuthState
    data object Ready : AuthState
}

/** Algo que han visto o leído varios contactos: "Ana y Luis han visto Severance". */
data class MediaTrend(val title: String, val type: MediaType, val people: List<UserProfile>, val averageRating: Float)

/** Una entrada de "Mi día": quién compartió qué y qué día. */
data class DailyEntry(val day: String, val person: UserProfile, val item: MediaItem)

/**
 * Estado común de la app en Android e iOS. Solo depende de [CirculoRepository], así que funciona
 * igual con los datos de demostración que con Firebase.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class AppViewModel(
    private val repository: CirculoRepository,
    private val settingsStore: SettingsStore = SettingsStore(),
    private val profileCache: ProfileCache = ProfileCache(),
) : ViewModel() {
    private fun <T> Flow<T>.state(initial: T): StateFlow<T> = stateIn(viewModelScope, SharingStarted.Eagerly, initial)

    val settings: StateFlow<AppSettings> = settingsStore.appSettings

    /** Sin Firebase: se puede entrar a la demo sin escribir nada. */
    val isDemo: Boolean = repository.isDemo

    val currentUid: StateFlow<String?> = repository.currentUid.state(null)

    // El perfil guardado en el dispositivo sale primero: la app se enseña sin esperar a Firestore.
    val myProfile: StateFlow<UserProfile?> = repository.currentUid
        .flatMapLatest { uid ->
            if (uid == null) {
                profileCache.clear()
                flowOf(null)
            } else {
                repository.myProfile()
                    .onEach { profile -> if (profile != null) profileCache.write(profile) }
                    .onStart { profileCache.read(uid)?.let { emit(it) } }
            }
        }
        .state(null)

    val authState: StateFlow<AuthState> = combine(repository.currentUid, myProfile) { uid, profile ->
        when {
            uid == null -> AuthState.SignedOut
            profile == null -> AuthState.Loading
            profile.firstName.isBlank() -> AuthState.NeedsProfile
            else -> AuthState.Ready
        }
    }.state(AuthState.Loading)

    val contacts: StateFlow<List<UserProfile>> = repository.contacts().state(emptyList())
    val requests: StateFlow<List<ContactRequest>> = repository.incomingRequests().state(emptyList())
    val privacy: StateFlow<PrivacySettings> = repository.privacy().state(PrivacySettings())
    val privateCircles: StateFlow<List<PrivateCircle>> = repository.privateCircles().state(emptyList())
    val sharedCircles: StateFlow<List<SharedCircle>> = repository.sharedCircles().state(emptyList())
    val circleSettings: StateFlow<Map<String, CircleSettings>> = repository.circleSettings().state(emptyMap())
    val circleInvites: StateFlow<List<CircleInvite>> = repository.circleInvites().state(emptyList())
    val feed: StateFlow<List<FeedEvent>> = repository.feed().state(emptyList())

    private val deviceAgenda = MutableStateFlow<DeviceAgendaSnapshot?>(null)

    /**
     * Contactos de la agenda del móvil que aún no están en Círculo. Sin permiso, el modo demo
     * enseña una agenda de ejemplo.
     */
    val agenda: StateFlow<List<DeviceContact>> =
        combine(deviceAgenda, contacts, settings) { snapshot, contacts, settings ->
            val source = when {
                !settings.showDeviceContacts || snapshot == null -> emptyList()
                snapshot.hasAccess -> snapshot.contacts
                else -> repository.sampleDeviceContacts
            }
            agendaNotInCirculo(source, contacts)
        }.state(emptyList())

    /** La interfaz entrega aquí lo que lee de la agenda del móvil. */
    fun onDeviceAgenda(hasAccess: Boolean, contacts: List<DeviceContact>) {
        deviceAgenda.value = DeviceAgendaSnapshot(hasAccess, contacts)
    }

    /** Círculos privados y compartidos activos (con lo que muestro en cada uno) para calcular permisos. */
    val privacyCircles: StateFlow<List<PrivateCircle>> =
        combine(currentUid, privateCircles, sharedCircles, circleSettings) { uid, own, shared, settings ->
            privacyCircles(uid, own, shared, settings)
        }.state(emptyList())

    /** Lo que han compartido mis contactos en "Mi día", agrupado por título. */
    val trends: StateFlow<List<MediaTrend>> = contacts.map { list ->
        val today = Dates.today()
        list.flatMap { person -> person.recentMedia(today).map { person to it } }
            .groupBy { (_, item) -> item.type to item.title.trim().lowercase() }
            .values
            .map { pairs ->
                val ratings = pairs.map { it.second.rating }.filter { it > 0 }
                MediaTrend(
                    title = pairs.first().second.title.trim(),
                    type = pairs.first().second.type,
                    people = pairs.map { it.first }.distinctBy { it.uid },
                    averageRating = if (ratings.isEmpty()) 0f else ratings.average().toFloat(),
                )
            }
            .sortedWith(compareByDescending<MediaTrend> { it.people.size }.thenByDescending { it.averageRating })
    }.state(emptyList())

    /** "Mi día" de mis contactos, del día más reciente al más antiguo. */
    val daily: StateFlow<List<DailyEntry>> = contacts.map { list ->
        val today = Dates.today()
        list.flatMap { person -> person.recentMedia(today).map { DailyEntry(it.day, person, it) } }
            .sortedWith(compareByDescending<DailyEntry> { it.day }.thenBy { it.person.displayName.lowercase() })
    }.state(emptyList())

    init {
        // Recalcula quién puede leer cada dato cuando cambian contactos, círculos o privacidad.
        // El repositorio solo escribe lo que cambia.
        viewModelScope.launch {
            authState.first { it == AuthState.Ready }
            combine(contacts, privateCircles, privacy, sharedCircles, circleSettings) { values -> values.toList() }
                .debounce(SYNC_DEBOUNCE_MS)
                .collectLatest { syncQuietly() }
        }
    }

    /** La sincronización es de fondo: si falla, se reintenta en el siguiente cambio. */
    private suspend fun syncQuietly() {
        try {
            repository.syncSharing()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Sin conexión o sin permisos: no se molesta al usuario por una tarea de fondo.
        }
    }

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun toast(message: String) {
        _messages.trySend(message)
    }

    private fun launchAction(success: String? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            runCatching { block() }
                .onSuccess { success?.let(_messages::trySend) }
                .onFailure { error -> friendlyError(error)?.let(_messages::trySend) }
            _busy.value = false
        }
    }

    // Privacidad

    fun categoriesFor(contactUid: String): Set<Category> = PrivacyResolver.categoriesFor(contactUid, privacyCircles.value, privacy.value)

    fun setDefaultCategories(categories: Set<Category>) = launchAction {
        repository.savePrivacy(privacy.value.copy(defaultCategories = categories.map { it.id }))
    }

    /** [value]: `true` permitir, `false` ocultar y `null` heredar de sus círculos. */
    fun setOverride(contactUid: String, category: Category, value: Boolean?) = launchAction {
        repository.savePrivacy(privacy.value.withOverride(contactUid, category, value))
    }

    // Ajustes

    fun updateSettings(block: (AppSettings) -> AppSettings) = settingsStore.update(block)

    // Acceso

    fun signIn(email: String, password: String) = launchAction { repository.signIn(email.trim(), password) }

    fun signUp(email: String, password: String) = launchAction { repository.signUp(email.trim(), password) }

    fun resetPassword(email: String) =
        launchAction("Te hemos enviado un correo para cambiar la contraseña") { repository.resetPassword(email.trim()) }

    fun signOut() = launchAction { repository.signOut() }

    // Perfil

    fun saveProfile(profile: UserProfile, onDone: () -> Unit = {}) = launchAction("Perfil actualizado") {
        repository.saveProfile(profile)
        onDone()
    }

    /** Guarda lo de hoy y conserva lo de los días anteriores que siguen dentro de la semana. */
    fun saveTodayMedia(items: List<MediaItem>, onDone: () -> Unit = {}) = launchAction("Compartido con tus contactos") {
        val me = myProfile.value ?: error("Tu perfil aún no se ha cargado")
        val today = Dates.today()
        val earlier = me.recentMedia(today).filter { it.day != today.toString() }
        val todays = items.filter { it.title.isNotBlank() }.map { it.copy(day = today.toString()) }
        repository.saveProfile(me.copy(dailyMedia = todays + earlier))
        onDone()
    }

    // Contactos

    fun sendRequest(code: String) = viewModelScope.launch {
        runCatching { repository.sendContactRequest(code) }
            .onSuccess { _messages.trySend(it) }
            .onFailure { error -> friendlyError(error)?.let(_messages::trySend) }
    }

    fun accept(request: ContactRequest) = launchAction("Contacto añadido") { repository.acceptRequest(request) }

    fun reject(request: ContactRequest) = launchAction { repository.rejectRequest(request) }

    fun removeContacts(uids: Set<String>) =
        launchAction(if (uids.size == 1) "Contacto eliminado" else "${uids.size} contactos eliminados") {
            uids.forEach { repository.removeContact(it) }
            privateCircles.value.filter { circle -> circle.memberIds.any { it in uids } }.forEach { circle ->
                repository.savePrivateCircle(circle.copy(memberIds = circle.memberIds - uids))
            }
        }

    // Círculos privados

    fun savePrivateCircle(circle: PrivateCircle) = launchAction("Círculo guardado") { repository.savePrivateCircle(circle) }

    fun deletePrivateCircle(id: String) = launchAction("Círculo eliminado") { repository.deletePrivateCircle(id) }

    // Círculos compartidos

    fun circleMembers(circleId: String): Flow<List<CircleMember>> = repository.circleMembers(circleId)

    fun createSharedCircle(name: String, categories: Set<Category>, invite: List<String>, onCreated: (String) -> Unit) =
        launchAction(if (invite.isEmpty()) "Círculo creado" else "Círculo creado e invitaciones enviadas") {
            onCreated(repository.createSharedCircle(name.trim(), categories.map { it.id }, invite))
        }

    fun inviteToCircle(circleId: String, uids: List<String>) =
        launchAction("Invitaciones enviadas") { repository.inviteToCircle(circleId, uids) }

    fun previewCircleCode(code: String, onFound: (CirclePreview) -> Unit) = launchAction {
        onFound(repository.previewCircleCode(code.trim().uppercase()))
    }

    fun joinCircleByCode(code: String, categories: Set<Category>) = launchAction("Te has unido al círculo") {
        repository.joinCircleByCode(code.trim().uppercase(), categories.map { it.id })
    }

    fun acceptCircleInvite(invite: CircleInvite, categories: Set<Category>) = launchAction("Te has unido a ${invite.circleName}") {
        repository.acceptCircleInvite(invite, categories.map { it.id })
    }

    fun rejectCircleInvite(invite: CircleInvite) = launchAction { repository.rejectCircleInvite(invite) }

    fun saveCircleSettings(settings: CircleSettings) = launchAction { repository.saveCircleSettings(settings) }

    fun renameCircle(circleId: String, name: String, alias: String, photo: String) = launchAction("Círculo actualizado") {
        val circle = sharedCircles.value.firstOrNull { it.id == circleId } ?: return@launchAction
        if ((name.isNotBlank() && name != circle.name) || photo != circle.photo) {
            repository.renameCircle(circleId, name.trim().ifBlank { circle.name }, photo)
        }
        val own = circleSettings.value[circleId] ?: CircleSettings(circleId)
        repository.saveCircleSettings(own.copy(alias = alias.trim()))
    }

    fun leaveCircle(circleId: String) = launchAction("Has salido del círculo") { repository.leaveCircle(circleId) }

    private companion object {
        const val SYNC_DEBOUNCE_MS = 1_500L
    }
}

private data class DeviceAgendaSnapshot(val hasAccess: Boolean, val contacts: List<DeviceContact>)
