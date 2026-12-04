package com.circulo.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.circulo.app.data.*
import com.circulo.app.util.Weeks
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.glance.appwidget.updateAll

/** Media agregada de varios contactos: "Ana, Luis y Marta han visto Dexter". */
data class MediaTrend(val title: String, val type: MediaType, val people: List<UserProfile>, val avgRating: Float)

/** Una entrada del diario: quién compartió qué y qué día. */
data class DailyEntry(val day: String, val person: UserProfile, val item: com.circulo.app.data.MediaItem)

sealed interface AuthState {
    data object Loading : AuthState
    data object SignedOut : AuthState
    data object NeedsProfile : AuthState
    data object Ready : AuthState
}

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel : ViewModel() {
    private val repo = ServiceLocator.repo
    private val store = ServiceLocator.settings

    private fun <T> Flow<T>.state(initial: T) = stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    val settings = store.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    /** null mientras se leen los ajustes (para no enseñar la guía un instante a quien ya la vio). */
    val onboardingDone: StateFlow<Boolean?> = store.settings.map { it.onboardingDone }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setOnboardingDone(done: Boolean) = updateSettings { it.copy(onboardingDone = done) }

    val myProfile = repo.myProfileFlow().state(null)

    val authState: StateFlow<AuthState> = repo.authState.flatMapLatest { uid ->
        if (uid == null) flowOf(AuthState.SignedOut)
        else repo.profileStateFlow(uid)
            .map { r ->
                val p = r?.getOrNull() ?: return@map if (r == null) AuthState.Loading else AuthState.NeedsProfile
                if (p.firstName.isBlank()) AuthState.NeedsProfile else AuthState.Ready
            }
            // Error de red/permisos: NO mandar al alta de perfil; reintentar con espera creciente
            .retryWhen { _, attempt ->
                emit(AuthState.Loading)
                delay(minOf(30_000L, 1_000L shl attempt.toInt().coerceAtMost(5)))
                true
            }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AuthState.Loading)

    val contacts = repo.contactsFlow().state(emptyList())
    val privacy = repo.privacyFlow().state(PrivacySettings())
    val sharedCircles = repo.sharedCirclesFlow().state(emptyList())
    val circleSettings = repo.circleSettingsFlow().state(emptyMap())
    val circleInvites = repo.circleInvitesFlow().state(emptyList())

    init {
        // Recalcula y publica quién ve cada categoría cuando cambian contactos, círculos o privacidad
        // (también cubre cuando otra persona acepta mi solicitud). Solo escribe lo que cambia.
        viewModelScope.launch {
            authState.filter { it == AuthState.Ready }.take(1).collect()
            combine(
                repo.contactIdsFlow(), repo.groupsFlow(), repo.privacyFlow(),
                repo.sharedCirclesFlow(), repo.circleSettingsFlow(),
            ) { a, b, c, d, e -> listOf(a, b, c, d, e) }
                .debounce(1_500)
                .collectLatest { runCatching { repo.syncShared() } }
        }
    }
    val groups = repo.groupsFlow().state(emptyList())
    val requests = repo.incomingRequestsFlow().state(emptyList())

    /** Círculos privados + compartidos activos (con lo que yo muestro en cada uno) para calcular permisos. */
    val privacyGroups: StateFlow<List<ContactGroup>> =
        combine(groups, sharedCircles, circleSettings) { g, s, cs -> privacyGroups(repo.uid, g, s, cs) }
            .state(emptyList())

    /** Lo que mis contactos han visto/jugado/leído esta semana, agrupado por título. */
    val trends: StateFlow<List<MediaTrend>> = contacts.map { list ->
        list
            .flatMap { p -> p.recentMedia.map { p to it } }
            .groupBy { it.second.key }
            .map { (_, pairs) ->
                val rated = pairs.map { it.second.rating }.filter { it > 0 }
                MediaTrend(
                    title = pairs.first().second.title.trim(),
                    type = pairs.first().second.mediaType,
                    people = pairs.map { it.first }.distinctBy { it.uid },
                    avgRating = if (rated.isEmpty()) 0f else rated.average().toFloat(),
                )
            }
            .sortedWith(compareByDescending<MediaTrend> { it.people.size }.thenByDescending { it.avgRating })
    }.state(emptyList())

    /** "Mi día" de mis contactos: lo que han compartido cada día (más reciente primero). */
    val daily: StateFlow<List<DailyEntry>> = contacts.map { list ->
        list.flatMap { p -> p.recentMedia.filter { it.day.isNotBlank() }.map { DailyEntry(it.day, p, it) } }
            .sortedWith(compareByDescending<DailyEntry> { it.day }.thenBy { it.person.displayName.lowercase() })
    }.state(emptyList())

    private val _events = MutableStateFlow<List<FeedEvent>>(emptyList())
    val events = _events.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    init {
        // Si falla la lectura de lo compartido, avisar (si no, las tarjetas salen vacías sin motivo aparente)
        viewModelScope.launch {
            repo.sharedReadError.filterNotNull().distinctUntilChanged().collect { msg ->
                _messages.trySend(
                    when {
                        "index" in msg.lowercase() || "FAILED_PRECONDITION" in msg -> "Falta el índice de Firestore para los datos compartidos (fields · readers)"
                        "PERMISSION_DENIED" in msg -> "Permiso denegado al leer datos compartidos: publica las reglas de Firestore"
                        else -> "No se pueden leer los datos que te comparten"
                    },
                )
            }
        }
    }

    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()

    fun toast(msg: String) { _messages.trySend(msg) }

    private fun run(success: String? = null, block: suspend () -> String?) {
        viewModelScope.launch {
            _busy.value = true
            runCatching { block() }
                .onSuccess { r -> (r ?: success)?.let(_messages::trySend) }
                .onFailure { _messages.trySend(friendlyError(it)) }
            _busy.value = false
        }
    }

    private fun friendlyError(t: Throwable): String {
        val m = t.message.orEmpty()
        return when {
            "CONFIGURATION_NOT_FOUND" in m -> "Firebase Authentication no está activado en el proyecto"
            t is com.google.firebase.auth.FirebaseAuthUserCollisionException -> "Ya existe una cuenta con ese correo"
            t is com.google.firebase.auth.FirebaseAuthWeakPasswordException -> "La contraseña es demasiado débil"
            t is com.google.firebase.auth.FirebaseAuthInvalidCredentialsException -> "Correo o contraseña incorrectos"
            t is com.google.firebase.auth.FirebaseAuthInvalidUserException -> "No existe ninguna cuenta con ese correo"
            t is com.google.firebase.FirebaseNetworkException -> "Sin conexión a internet"
            "PERMISSION_DENIED" in m -> "Permiso denegado: revisa las reglas de Firestore"
            "NOT_FOUND" in m && "database" in m.lowercase() -> "No existe la base de datos Firestore"
            else -> m.ifBlank { "Algo ha fallado" }
        }
    }

    // ---- Auth ----
    fun signIn(email: String, pass: String) = run { repo.signIn(email, pass); null }
    fun signUp(email: String, pass: String) = run { repo.signUp(email, pass); null }
    fun resetPassword(email: String) = run("Te hemos enviado un correo para cambiar la contraseña") { repo.resetPassword(email); null }
    fun signInWithGoogle(idToken: String) = run { repo.signInWithGoogle(idToken); null }
    fun signOut() {
        repo.signOut()
        // Olvidar la cuenta de Google elegida para que la próxima vez pregunte
        viewModelScope.launch {
            runCatching {
                androidx.credentials.CredentialManager.create(ServiceLocator.appContext)
                    .clearCredentialState(androidx.credentials.ClearCredentialStateRequest())
            }
        }
    }

    // ---- Perfil ----
    fun saveProfile(p: UserProfile, onDone: () -> Unit = {}) = run("Perfil actualizado ✅") {
        repo.saveProfile(p); onDone(); null
    }

    /** Guarda lo de hoy y conserva lo de los 6 días anteriores (lo más antiguo se descarta). */
    fun saveTodayMedia(today: List<com.circulo.app.data.MediaItem>, onDone: () -> Unit = {}) =
        run("¡Compartido con tus contactos! 🍿") {
            val me = myProfile.value ?: error("Perfil no cargado")
            val day = com.circulo.app.util.Days.today()
            val earlier = me.recentMedia.filter { it.day.isNotBlank() && it.day != day }
            val todays = today.filter { it.title.isNotBlank() }.map { it.copy(day = day) }
            repo.saveProfile(me.copy(weeklyMedia = todays + earlier), mediaEdited = true)
            onDone(); null
        }

    // ---- Contactos ----
    fun sendRequest(code: String) = run { repo.sendRequest(code, myProfile.value?.displayName ?: "") }
    fun accept(r: ContactRequest) = run("¡Contacto añadido!") { repo.accept(r); null }
    fun reject(r: ContactRequest) = run { repo.reject(r); null }
    fun removeContacts(uids: Collection<String>) = run(if (uids.size == 1) "Contacto eliminado" else "${uids.size} contactos eliminados") {
        uids.forEach { repo.removeContact(it) }
        groups.value.filter { g -> g.memberIds.any { it in uids } }
            .forEach { g -> repo.saveGroup(g.copy(memberIds = g.memberIds - uids.toSet())) }
        null
    }

    fun removeContact(uid: String) = run("Contacto eliminado") {
        repo.removeContact(uid)
        groups.value.filter { uid in it.memberIds }.forEach { repo.saveGroup(it.copy(memberIds = it.memberIds - uid)) }
        null
    }

    // ---- Grupos ----
    private suspend fun refreshWidgets() = runCatching {
        com.circulo.app.widget.GroupWidget().updateAll(ServiceLocator.appContext)
    }

    fun saveGroup(g: ContactGroup) = run("Grupo guardado") { repo.saveGroup(g); refreshWidgets(); null }
    fun deleteGroup(id: String) = run("Grupo eliminado") { repo.deleteGroup(id); refreshWidgets(); null }
    fun toggleMember(groupId: String, uid: String) = run {
        val g = groups.value.firstOrNull { it.id == groupId } ?: return@run null
        repo.saveGroup(g.copy(memberIds = if (uid in g.memberIds) g.memberIds - uid else g.memberIds + uid))
        refreshWidgets(); null
    }

    // ---- Novedades ----
    private val _refreshing = MutableStateFlow(false)
    val refreshing = _refreshing.asStateFlow()

    fun refreshEvents() = viewModelScope.launch {
        if (_refreshing.value) return@launch
        _refreshing.value = true
        val since = System.currentTimeMillis() - 21L * 86_400_000
        // IDs desde Firestore (no depende de que la lista de contactos ya esté cargada)
        runCatching { repo.eventsSince(since) }.onSuccess { _events.value = it }
        _refreshing.value = false
    }

    // ---- Círculos compartidos ----
    val myUid: String? get() = repo.uid

    fun circleMembers(cid: String) = repo.circleMembersFlow(cid)

    fun createSharedCircle(name: String, emoji: String, categories: List<String>, invite: List<String>, onCreated: (String) -> Unit) =
        run(if (invite.isEmpty()) "Círculo creado" else "Círculo creado e invitaciones enviadas") {
            val id = repo.createSharedCircle(name, emoji, categories, invite)
            onCreated(id); null
        }

    fun inviteToCircle(cid: String, uids: List<String>) = run("Invitaciones enviadas") { repo.inviteToCircle(cid, uids); null }

    fun previewCircleCode(code: String, onFound: (CircleCode) -> Unit) = run {
        val (_, c) = repo.circleByCode(code)
        onFound(c); null
    }

    fun joinCircleByCode(code: String, categories: List<String>) = run("¡Te has unido al círculo!") {
        repo.joinByCode(code, categories); null
    }

    fun acceptCircleInvite(inv: CircleInvite, categories: List<String>) = run("¡Te has unido a ${inv.circleName}!") {
        repo.acceptCircleInvite(inv, categories); null
    }

    fun rejectCircleInvite(inv: CircleInvite) = run { repo.rejectCircleInvite(inv); null }

    fun saveCircleSettings(s: CircleSettings) = run { repo.saveCircleSettings(s); null }

    fun renameCircle(cid: String, name: String, emoji: String, photo: String) =
        run("Círculo actualizado") { repo.renameCircle(cid, name, emoji, photo); null }

    fun leaveCircle(cid: String) = run("Has salido del círculo") { repo.leaveCircle(cid); null }

    // ---- Privacidad ----
    fun setDefaultCategories(cats: Set<Category>) = run {
        repo.savePrivacy(privacy.value.copy(defaultCategories = cats.map { it.id })); null
    }

    /** value: true permitir, false denegar, null heredar de sus círculos. */
    fun setOverride(contact: String, c: Category, value: Boolean?) = run {
        repo.savePrivacy(privacy.value.withOverride(contact, c, value)); null
    }

    fun updateSettings(block: (AppSettings) -> AppSettings) = viewModelScope.launch { store.update(block) }
}
