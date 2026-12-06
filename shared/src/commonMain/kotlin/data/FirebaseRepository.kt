package com.circulo.data

import com.circulo.domain.Category
import com.circulo.domain.CircleInvite
import com.circulo.domain.CircleMember
import com.circulo.domain.CircleSettings
import com.circulo.domain.ContactRequest
import com.circulo.domain.FeedEvent
import com.circulo.domain.PrivacyResolver
import com.circulo.domain.PrivacySettings
import com.circulo.domain.PrivateCircle
import com.circulo.domain.ProfileChanges
import com.circulo.domain.SharedCircle
import com.circulo.domain.UserProfile
import com.circulo.domain.privacyCircles
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.FirebaseAuth
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.Direction
import dev.gitlive.firebase.firestore.DocumentReference
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Implementación con Firebase (Auth y Firestore) mediante GitLive, común a Android e iOS.
 *
 * Estructura de Firestore:
 * - `users/{uid}`: lo básico (nombre, alias, foto, estado). Lo leen todos los contactos.
 * - `users/{uid}/private/full` y `private/privacy`: perfil completo y ajustes. Solo el dueño.
 * - `users/{uid}/fields/{categoría}`: los datos de una categoría y sus `readers`.
 * - `users/{uid}/contacts/{otherUid}`, `users/{uid}/groups/{id}`, `users/{uid}/events/{id}`.
 * - `codes/{code}`, `requests/{from_to}` y los círculos compartidos (`circles`, `circleCodes`, `circleInvites`).
 */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalTime::class)
class FirebaseRepository(private val auth: FirebaseAuth = Firebase.auth, private val db: FirebaseFirestore = Firebase.firestore) :
    CirculoRepository {

    private val uid: String? get() = auth.currentUser?.uid

    private fun requireUid(): String = requireNotNull(uid) { "No hay sesión iniciada" }

    // La sesión guardada se conoce al instante; authStateChanged tarda en dar su primer valor.
    override val currentUid: Flow<String?> = auth.authStateChanged.map { it?.uid }
        .onStart { emit(auth.currentUser?.uid) }
        .distinctUntilChanged()

    override suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email.trim(), password)
    }

    override suspend fun signUp(email: String, password: String) {
        auth.createUserWithEmailAndPassword(email.trim(), password)
    }

    override suspend fun resetPassword(email: String) = auth.sendPasswordResetEmail(email.trim())

    override suspend fun signOut() {
        auth.signOut()
        db.clearPersistence()
    }

    // region Referencias

    private fun user(id: String) = db.collection("users").document(id)

    private fun privateDoc(id: String, name: String) = user(id).collection("private").document(name)

    private fun circle(id: String) = db.collection("circles").document(id)

    private fun circleSettingsOf(id: String) = user(id).collection("circleSettings")

    /** Ejecuta [block] con el uid actual, o emite [empty] si no hay sesión. */
    private fun <T> whenSignedIn(empty: T, block: (String) -> Flow<T>): Flow<T> = currentUid.flatMapLatest { id ->
        if (id == null) flowOf(empty) else block(id).catch { emit(empty) }
    }

    // endregion

    // region Perfil

    override fun myProfile(): Flow<UserProfile?> = whenSignedIn(null) { id ->
        // Una cuenta recién creada aún no tiene perfil: perfil vacío, para que la app pida completarlo.
        privateDoc(id, "full").snapshots.map { it.toProfile() ?: UserProfile(uid = id) }
    }

    override suspend fun saveProfile(profile: UserProfile) {
        val me = requireUid()
        val old = privateDoc(me, "full").get().toProfile()
        val code = old?.shareCode?.takeIf { it.isNotBlank() } ?: reserveCode("codes") { ShareCode(me) }
        val toSave = profile.copy(uid = me, shareCode = code, updatedAt = now())
        val contactIds = contactIds(me)
        val readers = PrivacyResolver.readers(contactIds, allPrivacyCircles(me), currentPrivacy(me))

        val batch = db.batch()
        batch.set(privateDoc(me, "full"), toSave)
        batch.set(user(me), toSave.basicOnly())
        ProfileChanges.between(old, toSave, now()).forEach { event ->
            val eventReaders = Category.fromId(event.category)?.let(readers::getValue) ?: contactIds.sorted()
            if (eventReaders.isNotEmpty()) {
                batch.set(user(me).collection("events").document, event.copy(readers = eventReaders))
            }
        }
        batch.commit()
        refreshMyCircleCards(me, toSave)
        syncSharing()
    }

    // endregion

    // region Privacidad

    override fun privacy(): Flow<PrivacySettings> = whenSignedIn(PrivacySettings()) { id ->
        privateDoc(id, "privacy").snapshots.map { it.decodeOrNull<PrivacySettings>() ?: PrivacySettings() }
    }

    override suspend fun savePrivacy(settings: PrivacySettings) {
        privateDoc(requireUid(), "privacy").set(settings)
        syncSharing()
    }

    private suspend fun currentPrivacy(me: String): PrivacySettings =
        privateDoc(me, "privacy").get().decodeOrNull<PrivacySettings>() ?: PrivacySettings()

    override suspend fun syncSharing() {
        val me = uid ?: return
        val full = privateDoc(me, "full").get().toProfile() ?: return
        val readers = PrivacyResolver.readers(contactIds(me), allPrivacyCircles(me), currentPrivacy(me))
        val existing = user(me).collection("fields").get().documents
            .associate { it.id to it.decodeOrNull<SharedFields>()?.signature }
        val batch = db.batch()
        var writes = 0
        Category.entries.forEach { category ->
            val part = category.merge(UserProfile(), full)
            val categoryReaders = readers.getValue(category)
            val signature = "$part|${categoryReaders.joinToString(",")}".hashCode().toString()
            if (existing[category.id] != signature) {
                batch.set(
                    user(me).collection("fields").document(category.id),
                    SharedFields(ownerUid = me, readers = categoryReaders, signature = signature, part = part),
                )
                writes++
            }
        }
        if (writes > 0) batch.commit()
    }

    // endregion

    // region Contactos

    private suspend fun contactIds(me: String): List<String> = user(me).collection("contacts").get().documents.map { it.id }

    override fun contacts(): Flow<List<UserProfile>> = whenSignedIn(emptyList()) { me ->
        val ids = user(me).collection("contacts").snapshots.map { snap -> snap.documents.map { it.id } }
        val shared = db.collectionGroup("fields").where { "readers" contains me }.snapshots.map { snap ->
            snap.documents.mapNotNull { doc ->
                val category = Category.fromId(doc.id) ?: return@mapNotNull null
                val fields = doc.decodeOrNull<SharedFields>() ?: return@mapNotNull null
                Triple(fields.ownerUid, category, fields.part)
            }.groupBy({ it.first }) { it.second to it.third }
        }
        ids.distinctUntilChanged().flatMapLatest { list ->
            if (list.isEmpty()) {
                flowOf(emptyList())
            } else {
                val bases = combine(list.map { id -> user(id).snapshots.map { it.toProfile() } }) { it.filterNotNull() }
                combine(bases, shared) { profiles, parts ->
                    profiles
                        .map { base ->
                            parts[base.uid].orEmpty().fold(base) { acc, (category, part) -> category.merge(acc, part) }
                        }
                        .sortedBy { it.displayName.lowercase() }
                }
            }
        }
    }

    override suspend fun sendContactRequest(shareCode: String): String {
        val me = requireUid()
        val code = shareCode.trim().uppercase()
        val target = db.collection("codes").document(code).get().decodeOrNull<ShareCode>()?.uid
            ?: error("No existe nadie con el código $code")
        require(target != me) { "Ese es tu propio código" }
        check(!user(me).collection("contacts").document(target).get().exists) { "Ya es tu contacto" }

        val reverse = db.collection("requests").document("${target}_$me")
        if (runCatching { reverse.get().exists }.getOrDefault(false)) {
            acceptRequest(ContactRequest(id = reverse.id, fromUid = target, toUid = me))
            return "Ya sois contactos"
        }
        val mine = db.collection("requests").document("${me}_$target")
        check(!runCatching { mine.get().exists }.getOrDefault(false)) { "Ya le enviaste una solicitud" }
        val myName = privateDoc(me, "full").get().toProfile()?.displayName.orEmpty()
        mine.set(ContactRequest(fromUid = me, toUid = target, fromName = myName, createdAt = now()))
        return "Solicitud enviada"
    }

    override fun incomingRequests(): Flow<List<ContactRequest>> = whenSignedIn(emptyList()) { me ->
        db.collection("requests").where { "toUid" equalTo me }.snapshots.map { snap ->
            snap.documents.mapNotNull { doc -> doc.decodeOrNull<ContactRequest>()?.copy(id = doc.id) }
        }
    }

    override suspend fun acceptRequest(request: ContactRequest) {
        val me = requireUid()
        val since = ContactLink(now())
        db.batch()
            .set(user(me).collection("contacts").document(request.fromUid), since)
            .set(user(request.fromUid).collection("contacts").document(me), since)
            .delete(db.collection("requests").document(request.id))
            .commit()
        syncSharing()
    }

    override suspend fun rejectRequest(request: ContactRequest) {
        db.collection("requests").document(request.id).delete()
    }

    override suspend fun removeContact(uid: String) {
        val me = requireUid()
        db.batch()
            .delete(user(me).collection("contacts").document(uid))
            .delete(user(uid).collection("contacts").document(me))
            .commit()
        syncSharing()
    }

    // endregion

    // region Círculos privados

    override fun privateCircles(): Flow<List<PrivateCircle>> = whenSignedIn(emptyList()) { me ->
        user(me).collection("groups").snapshots.map { snap ->
            snap.documents
                .mapNotNull { doc -> doc.decodeOrNull<PrivateCircle>()?.copy(id = doc.id) }
                .sortedBy { it.name.lowercase() }
        }
    }

    override suspend fun savePrivateCircle(circle: PrivateCircle) {
        val groups = user(requireUid()).collection("groups")
        val ref = if (circle.id.isBlank()) groups.document else groups.document(circle.id)
        ref.set(circle)
        syncSharing()
    }

    override suspend fun deletePrivateCircle(id: String) {
        user(requireUid()).collection("groups").document(id).delete()
        syncSharing()
    }

    private suspend fun allPrivacyCircles(me: String): List<PrivateCircle> {
        val groups = user(me).collection("groups").get().documents
            .mapNotNull { doc -> doc.decodeOrNull<PrivateCircle>()?.copy(id = doc.id) }
        val shared = runCatching { mySharedCircles(me) }.getOrDefault(emptyList())
        val settings = runCatching {
            circleSettingsOf(me).get().documents.associate { doc ->
                doc.id to (doc.decodeOrNull<CircleSettings>() ?: CircleSettings()).copy(circleId = doc.id)
            }
        }.getOrDefault(emptyMap())
        return privacyCircles(me, groups, shared, settings)
    }

    // endregion

    // region Círculos compartidos

    private suspend fun mySharedCircles(me: String): List<SharedCircle> =
        db.collection("circles").where { "memberIds" contains me }.get().documents
            .mapNotNull { doc -> doc.decodeOrNull<SharedCircle>()?.copy(id = doc.id) }

    override fun sharedCircles(): Flow<List<SharedCircle>> = whenSignedIn(emptyList()) { me ->
        db.collection("circles").where { "memberIds" contains me }.snapshots.map { snap ->
            snap.documents
                .mapNotNull { doc -> doc.decodeOrNull<SharedCircle>()?.copy(id = doc.id) }
                .sortedBy { it.name.lowercase() }
        }
    }

    override fun circleSettings(): Flow<Map<String, CircleSettings>> = whenSignedIn(emptyMap()) { me ->
        circleSettingsOf(me).snapshots.map { snap ->
            snap.documents.associate { doc ->
                doc.id to (doc.decodeOrNull<CircleSettings>() ?: CircleSettings()).copy(circleId = doc.id)
            }
        }
    }

    override fun circleMembers(circleId: String): Flow<List<CircleMember>> = circle(circleId).collection("members").snapshots
        .map { snap -> snap.documents.mapNotNull { doc -> doc.decodeOrNull<CircleMember>()?.copy(uid = doc.id) } }
        .catch { emit(emptyList()) }

    override fun circleInvites(): Flow<List<CircleInvite>> = whenSignedIn(emptyList()) { me ->
        db.collection("circleInvites").where { "toUid" equalTo me }.snapshots.map { snap ->
            snap.documents
                .mapNotNull { doc -> doc.decodeOrNull<CircleInvite>()?.copy(id = doc.id) }
                .sortedByDescending { it.createdAt }
        }
    }

    private suspend fun myCard(me: String): CircleMember {
        val profile = privateDoc(me, "full").get().toProfile() ?: error("Completa tu perfil primero")
        return CircleMember(firstName = profile.firstName, photo = profile.photo)
    }

    private suspend fun refreshMyCircleCards(me: String, profile: UserProfile) {
        val circles = runCatching { mySharedCircles(me) }.getOrDefault(emptyList())
        if (circles.isEmpty()) return
        val card = CircleMember(firstName = profile.firstName, photo = profile.photo)
        val batch = db.batch()
        circles.forEach { batch.set(circle(it.id).collection("members").document(me), card) }
        batch.commit()
    }

    override suspend fun createSharedCircle(name: String, categories: List<String>, invite: List<String>): String {
        val me = requireUid()
        val ref = db.collection("circles").document
        val trimmed = name.trim()
        db.batch()
            .set(ref, SharedCircle(name = trimmed, memberIds = listOf(me), createdBy = me, createdAt = now()))
            .set(ref.collection("members").document(me), myCard(me))
            .set(circleSettingsOf(me).document(ref.id), CircleSettings(categories = categories))
            .commit()
        val code = reserveCode("circleCodes") { CircleCode(circleId = ref.id, name = trimmed) }
        ref.updateFields { "code" to code }
        inviteToCircle(ref.id, invite)
        return ref.id
    }

    override suspend fun inviteToCircle(circleId: String, uids: List<String>) {
        val me = requireUid()
        if (uids.isEmpty()) return
        val target = circle(circleId).get().decodeOrNull<SharedCircle>() ?: error("El círculo ya no existe")
        val myName = privateDoc(me, "full").get().toProfile()?.displayName.orEmpty()
        val batch = db.batch()
        uids.filter { it != me && it !in target.memberIds }.forEach { to ->
            batch.set(
                db.collection("circleInvites").document("${circleId}_$to"),
                CircleInvite(
                    circleId = circleId,
                    circleName = target.name,
                    fromUid = me,
                    fromName = myName,
                    toUid = to,
                    createdAt = now(),
                ),
            )
        }
        batch.commit()
    }

    override suspend fun acceptCircleInvite(invite: CircleInvite, categories: List<String>) {
        try {
            join(invite.circleId, joinCode = null, categories = categories)
        } finally {
            deleteQuietly(db.collection("circleInvites").document(invite.id))
        }
    }

    override suspend fun rejectCircleInvite(invite: CircleInvite) {
        db.collection("circleInvites").document(invite.id).delete()
    }

    override suspend fun previewCircleCode(code: String): CirclePreview {
        val normalized = code.trim().uppercase()
        val target = db.collection("circleCodes").document(normalized).get().decodeOrNull<CircleCode>()
            ?: error("No existe ningún círculo con el código $normalized")
        return CirclePreview(circleId = target.circleId, name = target.name, code = normalized)
    }

    override suspend fun joinCircleByCode(code: String, categories: List<String>) {
        val preview = previewCircleCode(code)
        join(preview.circleId, joinCode = preview.code, categories = categories)
    }

    /** Me añado a `memberIds` (las reglas exigen invitación o código). Con 3 miembros, se activa. */
    private suspend fun join(circleId: String, joinCode: String?, categories: List<String>) {
        val me = requireUid()
        val ref = circle(circleId)
        db.batch()
            .updateFields(ref) {
                "memberIds" to FieldValue.arrayUnion(me)
                if (joinCode != null) "joinCode" to joinCode
            }
            .set(ref.collection("members").document(me), myCard(me))
            .set(circleSettingsOf(me).document(circleId), CircleSettings(categories = categories))
            .commit()
        val joined = ref.get().decodeOrNull<SharedCircle>() ?: return
        if (!joined.activated && joined.memberIds.size >= SharedCircle.MIN_MEMBERS) ref.updateFields { "activated" to true }
        syncSharing()
    }

    override suspend fun renameCircle(circleId: String, name: String, photo: String) {
        val target = circle(circleId).get().decodeOrNull<SharedCircle>() ?: error("El círculo ya no existe")
        val batch = db.batch().updateFields(circle(circleId)) {
            "name" to name.trim()
            "photo" to photo
        }
        if (target.code.isNotBlank()) {
            batch.updateFields(db.collection("circleCodes").document(target.code)) { "name" to name.trim() }
        }
        batch.commit()
    }

    override suspend fun saveCircleSettings(settings: CircleSettings) {
        circleSettingsOf(requireUid()).document(settings.circleId).set(settings)
        syncSharing()
    }

    /** Salir. Si con mi salida queda una sola persona, el círculo se borra para todos. */
    override suspend fun leaveCircle(circleId: String) {
        val me = requireUid()
        val ref = circle(circleId)
        val target = ref.get().decodeOrNull<SharedCircle>()
        val batch = db.batch().delete(circleSettingsOf(me).document(circleId))
        when {
            target == null -> Unit

            target.memberIds.size <= 2 -> {
                target.memberIds.forEach { batch.delete(ref.collection("members").document(it)) }
                if (target.code.isNotBlank()) batch.delete(db.collection("circleCodes").document(target.code))
                batch.delete(ref)
            }

            else -> {
                batch.updateFields(ref) { "memberIds" to FieldValue.arrayRemove(me) }
                batch.delete(ref.collection("members").document(me))
            }
        }
        batch.commit()
        syncSharing()
    }

    // endregion

    // region Novedades

    override fun feed(): Flow<List<FeedEvent>> = whenSignedIn(emptyList()) { me ->
        db.collectionGroup("events")
            .where { "readers" contains me }
            .where { "at" greaterThan now() - FEED_WINDOW_MILLIS }
            .orderBy("at", Direction.DESCENDING)
            .limit(FEED_LIMIT)
            .snapshots
            .map { snap -> snap.documents.mapNotNull { doc -> doc.decodeOrNull<FeedEvent>()?.copy(id = doc.id) } }
    }

    // endregion

    /** Reserva un código libre de 6 caracteres en [collection] con una transacción. */
    private suspend inline fun <reified T : Any> reserveCode(collection: String, crossinline value: () -> T): String {
        repeat(CODE_ATTEMPTS) {
            val code = ShareCodes.random()
            val ref = db.collection(collection).document(code)
            val reserved = db.runTransaction {
                if (get(ref).exists) {
                    false
                } else {
                    set(ref, value())
                    true
                }
            }
            if (reserved) return code
        }
        error("No se pudo generar un código")
    }

    private fun now(): Long = Clock.System.now().toEpochMilliseconds()

    /** Borra sin propagar errores: si el documento ya no existe, no hay nada que limpiar. */
    private suspend fun deleteQuietly(ref: DocumentReference) {
        try {
            ref.delete()
        } catch (e: FirebaseFirestoreException) {
            println("No se pudo borrar ${ref.path}: ${e.message}")
        }
    }

    private companion object {
        const val CODE_ATTEMPTS = 10
        const val FEED_LIMIT = 150
        const val FEED_WINDOW_MILLIS = 14L * 24 * 3_600_000
    }
}

private fun DocumentSnapshot.toProfile(): UserProfile? = decodeOrNull<UserProfile>()?.copy(uid = id)

private inline fun <reified T> DocumentSnapshot.decodeOrNull(): T? = if (exists) runCatching { data<T>() }.getOrNull() else null

/** Documento `users/{uid}/fields/{categoría}`: los datos de la categoría y quién puede leerlos. */
@Serializable
private data class SharedFields(
    val ownerUid: String = "",
    val readers: List<String> = emptyList(),
    val signature: String = "",
    val part: UserProfile = UserProfile(),
)

@Serializable
private data class ShareCode(val uid: String = "")

@Serializable
private data class CircleCode(val circleId: String = "", val name: String = "")

@Serializable
private data class ContactLink(val since: Long = 0)

/** Generador de códigos legibles: sin 0/O ni 1/I. */
internal object ShareCodes {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val LENGTH = 6

    fun random(): String = (1..LENGTH).map { ALPHABET.random() }.joinToString("")
}
