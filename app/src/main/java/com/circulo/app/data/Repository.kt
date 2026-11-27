package com.circulo.app.data

import com.circulo.app.util.Weeks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await

/**
 * Acceso a Firebase. Estructura de Firestore:
 *  users/{uid}                     perfil
 *  users/{uid}/contacts/{otherUid} relación aceptada (bidireccional)
 *  users/{uid}/groups/{id}         grupos privados
 *  users/{uid}/events/{id}         novedades que leen los contactos
 *  codes/{code}                    código para agregar -> uid
 *  requests/{from_to}              solicitudes pendientes
 */
@OptIn(ExperimentalCoroutinesApi::class)
class Repository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    val uid: String? get() = auth.currentUser?.uid

    val authState: Flow<String?> = callbackFlow {
        val l = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(l)
        awaitClose { auth.removeAuthStateListener(l) }
    }.distinctUntilChanged()

    suspend fun signIn(email: String, pass: String) { auth.signInWithEmailAndPassword(email.trim(), pass).await() }
    suspend fun signUp(email: String, pass: String) { auth.createUserWithEmailAndPassword(email.trim(), pass).await() }
    suspend fun resetPassword(email: String) { auth.sendPasswordResetEmail(email.trim()).await() }
    fun signOut() = auth.signOut()

    private fun user(id: String) = db.collection("users").document(id)
    private fun me() = user(requireNotNull(uid) { "No hay sesión" })

    // ---------- Perfil ----------

    fun profileFlow(id: String): Flow<UserProfile?> =
        user(id).snapshots().map { it.toObject(UserProfile::class.java) }

    /**
     * Perfil del usuario con certeza: emite null mientras no se sepa (snapshot de caché sin documento,
     * p. ej. primer arranque sin red) y Result.success(perfil o null) cuando el servidor lo confirma.
     */
    fun profileStateFlow(id: String): Flow<Result<UserProfile?>?> =
        user(id).snapshots().map { s ->
            if (!s.exists() && s.metadata.isFromCache) null
            else Result.success(s.toObject(UserProfile::class.java))
        }

    fun myProfileFlow(): Flow<UserProfile?> =
        authState.flatMapLatest { u -> if (u == null) flowOf(null) else profileFlow(u).catch { emit(null) } }

    suspend fun getProfile(id: String, fromCache: Boolean = false): UserProfile? =
        user(id).get(if (fromCache) Source.CACHE else Source.DEFAULT).await().toObject(UserProfile::class.java)

    /** Guarda el perfil y genera eventos de los cambios importantes para los contactos. */
    suspend fun saveProfile(new: UserProfile, mediaEdited: Boolean = false) {
        val myUid = requireNotNull(uid)
        val old = runCatching { getProfile(myUid) }.getOrNull()
        val code = old?.shareCode?.takeIf { it.isNotBlank() } ?: reserveShareCode(myUid)
        val toSave = new.copy(
            uid = myUid, shareCode = code, updatedAt = System.currentTimeMillis(),
            mediaWeek = if (mediaEdited) Weeks.current() else (old?.mediaWeek ?: ""),
            weeklyMedia = if (mediaEdited) new.weeklyMedia else (old?.weeklyMedia ?: emptyList()),
        )
        val batch = db.batch()
        batch.set(user(myUid), toSave)
        diffEvents(old, toSave).forEach { batch.set(user(myUid).collection("events").document(), it) }
        batch.commit().await()
    }

    private fun diffEvents(old: UserProfile?, new: UserProfile): List<FeedEvent> {
        val now = System.currentTimeMillis()
        val n = new.displayName
        val out = mutableListOf<FeedEvent>()
        fun change(text: String) {
            out += FeedEvent(ownerUid = new.uid, ownerName = n, kind = FeedEvent.KIND_CHANGE, text = text, at = now)
        }

        if (old != null && old.firstName.isNotBlank()) {
            if (old.phone != new.phone && new.phone.isNotBlank()) change("$n ha cambiado de número de teléfono 📱")
            if (old.homeAddress != new.homeAddress && new.homeAddress.isNotBlank()) change("$n se ha mudado 🏠")
            if (old.job != new.job && new.job.isNotBlank()) change("$n ahora trabaja como ${new.job} 💼")
            if (old.workAddress != new.workAddress && new.workAddress.isNotBlank()) change("$n ha cambiado de lugar de trabajo")
            if (old.relationship != new.relationship || old.partnerName != new.partnerName) {
                if (new.partnerName.isNotBlank()) change("$n ahora está con ${new.partnerName} ❤️")
                else if (new.relationshipEnum != Relationship.NO_DICE) change("$n ha actualizado su situación sentimental")
            }
            val oldPets = old.pets.map { it.name.lowercase() }.toSet()
            new.pets.filter { it.name.isNotBlank() && it.name.lowercase() !in oldPets }
                .forEach { change("$n tiene una nueva mascota: ${it.name} 🐾") }
            if (old.status != new.status && new.status.isNotBlank()) change("$n: \"${new.status}\"")
            if (old.birthday.isBlank() && new.birthday.isNotBlank()) change("$n ha añadido su cumpleaños 🎂")
        }

        // Contenido nuevo de esta semana (también en el primer guardado)
        val prevKeys = if (old?.mediaWeek == new.mediaWeek) old.weeklyMedia.map { it.key }.toSet() else emptySet()
        new.weeklyMedia.filter { it.title.isNotBlank() && it.key !in prevKeys }.forEach { m ->
            out += FeedEvent(
                ownerUid = new.uid, ownerName = n, kind = FeedEvent.KIND_MEDIA,
                text = "$n ${m.mediaType.verb} ${m.title.trim()} esta semana ${m.mediaType.emoji}",
                mediaTitle = m.title.trim(), mediaType = m.type, at = now,
            )
        }
        return out
    }

    private suspend fun reserveShareCode(myUid: String): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        repeat(10) {
            val code = (1..6).map { alphabet.random() }.joinToString("")
            val ref = db.collection("codes").document(code)
            val ok = db.runTransaction { tx ->
                if (tx.get(ref).exists()) false else { tx.set(ref, mapOf("uid" to myUid)); true }
            }.await()
            if (ok) return code
        }
        error("No se pudo generar un código")
    }

    // ---------- Contactos ----------

    fun contactIdsFlow(): Flow<List<String>> = authState.flatMapLatest { u ->
        if (u == null) flowOf(emptyList())
        else user(u).collection("contacts").snapshots().map { s -> s.documents.map { it.id } }.catch { emit(emptyList()) }
    }

    /**
     * Perfiles de mis contactos en tiempo real, ordenados por nombre.
     * Mantiene un listener por contacto y solo añade/quita los que cambian
     * (antes se recreaban todos y se releían todos los perfiles en cada alta/baja).
     */
    fun contactsFlow(): Flow<List<UserProfile>> = channelFlow {
        val regs = HashMap<String, ListenerRegistration>()
        val profiles = HashMap<String, UserProfile>()
        var loaded = false
        fun publish() { if (loaded) trySend(profiles.values.sortedBy { it.displayName.lowercase() }) }
        try {
            contactIdsFlow().collect { ids ->
                val wanted = ids.toSet()
                (regs.keys - wanted).forEach { id -> regs.remove(id)?.remove(); profiles.remove(id) }
                (wanted - regs.keys).forEach { id ->
                    regs[id] = user(id).addSnapshotListener { s, _ ->
                        if (id !in regs) return@addSnapshotListener
                        val p = s?.toObject(UserProfile::class.java)
                        if (p != null) profiles[id] = p else profiles.remove(id)
                        publish()
                    }
                }
                loaded = true
                publish()
            }
        } finally {
            regs.values.forEach { it.remove() }
        }
    }.flowOn(Dispatchers.Main) // listeners y estado en el hilo principal: sin carreras

    suspend fun contactIds(): List<String> =
        me().collection("contacts").get().await().documents.map { it.id }

    suspend fun sendRequest(rawCode: String, myName: String): String {
        val myUid = requireNotNull(uid)
        val code = rawCode.trim().uppercase()
        val target = db.collection("codes").document(code).get().await().getString("uid")
            ?: error("No existe ningún usuario con el código $code")
        require(target != myUid) { "Ese es tu propio código 😄" }
        if (me().collection("contacts").document(target).get().await().exists()) error("Ya lo tienes agregado")
        // Si el otro ya me lo había pedido, se acepta directamente
        val reverse = db.collection("requests").document("${target}_$myUid")
        if (runCatching { reverse.get().await().exists() }.getOrDefault(false)) {
            accept(ContactRequest(id = reverse.id, fromUid = target, toUid = myUid))
            return "¡Ya sois contactos!"
        }
        val mine = db.collection("requests").document("${myUid}_$target")
        if (runCatching { mine.get().await().exists() }.getOrDefault(false)) error("Ya le enviaste una solicitud")
        mine.set(ContactRequest(fromUid = myUid, toUid = target, fromName = myName, createdAt = System.currentTimeMillis()))
            .await()
        return "Solicitud enviada"
    }

    fun incomingRequestsFlow(): Flow<List<ContactRequest>> = authState.flatMapLatest { u ->
        if (u == null) flowOf(emptyList())
        else db.collection("requests").whereEqualTo("toUid", u).snapshots()
            .map { it.toObjects(ContactRequest::class.java) }.catch { emit(emptyList()) }
    }

    suspend fun accept(req: ContactRequest) {
        val myUid = requireNotNull(uid)
        val since = mapOf("since" to System.currentTimeMillis())
        db.batch()
            .set(user(myUid).collection("contacts").document(req.fromUid), since)
            .set(user(req.fromUid).collection("contacts").document(myUid), since)
            .delete(db.collection("requests").document(req.id))
            .commit().await()
    }

    suspend fun reject(req: ContactRequest) {
        db.collection("requests").document(req.id).delete().await()
    }

    suspend fun removeContact(other: String) {
        val myUid = requireNotNull(uid)
        db.batch()
            .delete(user(myUid).collection("contacts").document(other))
            .delete(user(other).collection("contacts").document(myUid))
            .commit().await()
    }

    // ---------- Grupos ----------

    fun groupsFlow(): Flow<List<ContactGroup>> = authState.flatMapLatest { u ->
        if (u == null) flowOf(emptyList())
        else user(u).collection("groups").snapshots()
            .map { s -> s.toObjects(ContactGroup::class.java).sortedBy { it.name.lowercase() } }
            .catch { emit(emptyList()) }
    }

    suspend fun groups(): List<ContactGroup> =
        me().collection("groups").get().await().toObjects(ContactGroup::class.java)

    suspend fun group(id: String): ContactGroup? =
        me().collection("groups").document(id).get().await().toObject(ContactGroup::class.java)

    suspend fun saveGroup(g: ContactGroup) {
        val col = me().collection("groups")
        (if (g.id.isBlank()) col.document() else col.document(g.id)).set(g).await()
    }

    suspend fun deleteGroup(id: String) {
        me().collection("groups").document(id).delete().await()
    }

    // ---------- Novedades ----------

    suspend fun eventsSince(contactIds: List<String>, since: Long): List<FeedEvent> =
        contactIds.flatMap { id ->
            runCatching {
                user(id).collection("events").whereGreaterThan("at", since)
                    .orderBy("at", Query.Direction.DESCENDING).limit(30).get().await()
                    .toObjects(FeedEvent::class.java)
            }.getOrDefault(emptyList())
        }.sortedByDescending { it.at }
}
