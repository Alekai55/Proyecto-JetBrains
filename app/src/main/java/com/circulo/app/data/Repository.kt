package com.circulo.app.data

import com.circulo.app.util.Weeks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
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
 *  users/{uid}                     perfil básico (nombre, alias, foto, estado): lo ven todos los contactos
 *  users/{uid}/private/full        perfil completo (solo el dueño)
 *  users/{uid}/private/privacy     ajustes de privacidad (solo el dueño)
 *  users/{uid}/fields/{categoría}  datos de una categoría + readers (quién puede leerlos)
 *  users/{uid}/contacts/{otherUid} relación aceptada (bidireccional)
 *  users/{uid}/groups/{id}         grupos privados
 *  users/{uid}/events/{id}         novedades (+ categoría y readers)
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

    private fun privateDoc(id: String, name: String) = user(id).collection("private").document(name)

    /** Mi perfil completo (users/{uid}/private/full). Si aún no existe (datos antiguos), el documento base. */
    fun myProfileFlow(): Flow<UserProfile?> = authState.flatMapLatest { u ->
        if (u == null) flowOf(null)
        else combine(
            privateDoc(u, "full").snapshots().map { it.toObject(UserProfile::class.java) }.catch { emit(null) },
            profileFlow(u).catch { emit(null) },
        ) { full, base -> full ?: base }
    }

    suspend fun myFullProfile(): UserProfile? {
        val u = uid ?: return null
        return privateDoc(u, "full").get().await().toObject(UserProfile::class.java) ?: getProfile(u)
    }

    // ---------- Privacidad ----------

    fun privacyFlow(): Flow<PrivacySettings> = authState.flatMapLatest { u ->
        if (u == null) flowOf(PrivacySettings())
        else privateDoc(u, "privacy").snapshots()
            .map { it.toObject(PrivacySettings::class.java) ?: PrivacySettings() }
            .catch { emit(PrivacySettings()) }
    }

    suspend fun privacy(): PrivacySettings =
        privateDoc(requireNotNull(uid), "privacy").get().await().toObject(PrivacySettings::class.java) ?: PrivacySettings()

    suspend fun savePrivacy(p: PrivacySettings) { privateDoc(requireNotNull(uid), "privacy").set(p).await() }

    /**
     * Publica cada categoría en users/{uid}/fields/{cat} con sus lectores.
     * Solo escribe las que cambian (firma de datos + lectores), así que es barato llamarlo a menudo.
     * Migra perfiles antiguos (todo en users/{uid}) al formato nuevo.
     */
    suspend fun syncShared() {
        val myUid = uid ?: return
        val fullRef = privateDoc(myUid, "full")
        var full = fullRef.get().await().toObject(UserProfile::class.java)
        var migrate = false
        if (full == null) {
            full = getProfile(myUid) ?: return
            if (full.firstName.isBlank()) return
            fullRef.set(full).await()
            migrate = true
        }
        val readers = PrivacyResolver.readers(contactIds(), groups(), privacy())
        val existing = user(myUid).collection("fields").get().await().documents.associateBy { it.id }
        val batch = db.batch()
        var writes = 0
        Category.entries.forEach { c ->
            val data = c.project(full)
            val r = readers.getValue(c)
            val sig = (data.toString() + "|" + r.joinToString(",")).hashCode().toString()
            if (existing[c.id]?.getString("sig") != sig) {
                batch.set(
                    user(myUid).collection("fields").document(c.id),
                    data + mapOf("readers" to r, "ownerUid" to myUid, "sig" to sig),
                )
                writes++
            }
        }
        if (migrate) { batch.set(user(myUid), full.basicOnly()); writes++ }
        if (writes > 0) batch.commit().await()
    }

    suspend fun getProfile(id: String, fromCache: Boolean = false): UserProfile? =
        user(id).get(if (fromCache) Source.CACHE else Source.DEFAULT).await().toObject(UserProfile::class.java)

    /** Guarda el perfil y genera eventos de los cambios importantes para los contactos. */
    suspend fun saveProfile(new: UserProfile, mediaEdited: Boolean = false) {
        val myUid = requireNotNull(uid)
        val old = runCatching { myFullProfile() }.getOrNull()
        val code = old?.shareCode?.takeIf { it.isNotBlank() } ?: reserveShareCode(myUid)
        val toSave = new.copy(
            uid = myUid, shareCode = code, updatedAt = System.currentTimeMillis(),
            mediaWeek = if (mediaEdited) Weeks.current() else (old?.mediaWeek ?: ""),
            weeklyMedia = if (mediaEdited) new.weeklyMedia else (old?.weeklyMedia ?: emptyList()),
        )
        val ids = runCatching { contactIds() }.getOrDefault(emptyList())
        val readers = PrivacyResolver.readers(
            ids,
            runCatching { groups() }.getOrDefault(emptyList()),
            runCatching { privacy() }.getOrDefault(PrivacySettings()),
        )
        val batch = db.batch()
        batch.set(privateDoc(myUid, "full"), toSave)
        batch.set(user(myUid), toSave.basicOnly())
        diffEvents(old, toSave).forEach { e ->
            // Cada novedad solo la leen quienes pueden ver esa categoría (básico = todos)
            val r = Category.of(e.category)?.let { readers.getValue(it) } ?: ids.sorted()
            if (r.isNotEmpty()) batch.set(user(myUid).collection("events").document(), e.copy(readers = r))
        }
        batch.commit().await()
        syncShared()
    }

    private fun diffEvents(old: UserProfile?, new: UserProfile): List<FeedEvent> {
        val now = System.currentTimeMillis()
        val n = new.displayName
        val out = mutableListOf<FeedEvent>()
        fun change(text: String, cat: Category?) {
            out += FeedEvent(
                ownerUid = new.uid, ownerName = n, kind = FeedEvent.KIND_CHANGE, text = text, at = now,
                category = cat?.id ?: "",
            )
        }

        if (old != null && old.firstName.isNotBlank()) {
            if (old.phone != new.phone && new.phone.isNotBlank()) change("$n ha cambiado de número de teléfono 📱", Category.CONTACT)
            if (old.homeAddress != new.homeAddress && new.homeAddress.isNotBlank()) change("$n se ha mudado 🏠", Category.HOME)
            if (old.job != new.job && new.job.isNotBlank()) change("$n ahora trabaja como ${new.job} 💼", Category.WORK)
            if (old.workAddress != new.workAddress && new.workAddress.isNotBlank()) change("$n ha cambiado de lugar de trabajo", Category.WORK)
            if (old.relationship != new.relationship || old.partnerName != new.partnerName) {
                if (new.partnerName.isNotBlank()) change("$n ahora está con ${new.partnerName} ❤️", Category.PARTNER)
                else if (new.relationshipEnum != Relationship.NO_DICE) change("$n ha actualizado su situación sentimental", Category.PARTNER)
            }
            val oldPets = old.pets.map { it.name.lowercase() }.toSet()
            new.pets.filter { it.name.isNotBlank() && it.name.lowercase() !in oldPets }
                .forEach { change("$n tiene una nueva mascota: ${it.name} 🐾", Category.PETS) }
            if (old.status != new.status && new.status.isNotBlank()) change("$n: \"${new.status}\"", null)
            if (old.birthday.isBlank() && new.birthday.isNotBlank()) change("$n ha añadido su cumpleaños 🎂", Category.BIRTHDAY)
        }

        // Contenido nuevo de esta semana (también en el primer guardado)
        val prevKeys = if (old?.mediaWeek == new.mediaWeek) old.weeklyMedia.map { it.key }.toSet() else emptySet()
        new.weeklyMedia.filter { it.title.isNotBlank() && it.key !in prevKeys }.forEach { m ->
            out += FeedEvent(
                ownerUid = new.uid, ownerName = n, kind = FeedEvent.KIND_MEDIA,
                text = "$n ${m.mediaType.verb} ${m.title.trim()} esta semana ${m.mediaType.emoji}",
                mediaTitle = m.title.trim(), mediaType = m.type, at = now, category = Category.TASTES.id,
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

    /** Documentos de categorías que otros comparten conmigo (una sola consulta para todos). */
    private fun sharedWithMe(me: String) = db.collectionGroup("fields").whereArrayContains("readers", me)

    private fun ownerOf(d: DocumentSnapshot) = d.reference.parent.parent?.id

    private fun groupShared(docs: List<DocumentSnapshot>, only: Collection<String>? = null): Map<String, Map<Category, UserProfile>> =
        docs.mapNotNull { d ->
            val owner = ownerOf(d)?.takeIf { only == null || it in only } ?: return@mapNotNull null
            val c = Category.of(d.id) ?: return@mapNotNull null
            val part = d.toObject(UserProfile::class.java) ?: return@mapNotNull null
            Triple(owner, c, part)
        }.groupBy({ it.first }) { it.second to it.third }.mapValues { it.value.toMap() }

    private fun mergeShared(base: UserProfile, parts: Map<Category, UserProfile>?) =
        parts.orEmpty().entries.fold(base) { acc, (c, part) -> c.merge(acc, part) }

    /**
     * Perfiles de mis contactos en tiempo real (lo básico + las categorías que me permiten ver),
     * ordenados por nombre. Un listener por perfil base (gestionados de forma incremental)
     * y un único listener para todas las categorías compartidas conmigo.
     */
    fun contactsFlow(): Flow<List<UserProfile>> = authState.flatMapLatest { me ->
        if (me == null) flowOf(emptyList()) else channelFlow {
            val regs = HashMap<String, ListenerRegistration>()
            val bases = HashMap<String, UserProfile>()
            var shared: Map<String, Map<Category, UserProfile>> = emptyMap()
            var loaded = false
            fun publish() {
                if (loaded) trySend(
                    bases.values.map { mergeShared(it, shared[it.uid]) }.sortedBy { it.displayName.lowercase() },
                )
            }
            val sharedReg = sharedWithMe(me).addSnapshotListener { snap, _ ->
                snap ?: return@addSnapshotListener
                shared = groupShared(snap.documents)
                publish()
            }
            try {
                contactIdsFlow().collect { ids ->
                    val wanted = ids.toSet()
                    (regs.keys - wanted).forEach { id -> regs.remove(id)?.remove(); bases.remove(id) }
                    (wanted - regs.keys).forEach { id ->
                        regs[id] = user(id).addSnapshotListener { snap, _ ->
                            if (id !in regs) return@addSnapshotListener
                            val p = snap?.toObject(UserProfile::class.java)
                            if (p != null) bases[id] = p else bases.remove(id)
                            publish()
                        }
                    }
                    loaded = true
                    publish()
                }
            } finally {
                sharedReg.remove()
                regs.values.forEach { it.remove() }
            }
        }.flowOn(Dispatchers.Main) // listeners y estado en el hilo principal: sin carreras
    }

    /** Lectura puntual de perfiles de contactos con lo que me comparten (widget y notificaciones). */
    suspend fun contactProfiles(ids: Collection<String>): List<UserProfile> {
        val me = uid ?: return emptyList()
        if (ids.isEmpty()) return emptyList()
        val docs = runCatching { sharedWithMe(me).get().await().documents }.getOrDefault(emptyList())
        val shared = groupShared(docs, ids)
        return ids.mapNotNull { id -> runCatching { getProfile(id) }.getOrNull()?.let { mergeShared(it, shared[id]) } }
    }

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

    /** Novedades que mis contactos me dejan ver (una sola consulta para todos). */
    suspend fun eventsSince(since: Long): List<FeedEvent> {
        val me = uid ?: return emptyList()
        return db.collectionGroup("events")
            .whereArrayContains("readers", me)
            .whereGreaterThan("at", since)
            .orderBy("at", Query.Direction.DESCENDING)
            .limit(150).get().await()
            .toObjects(FeedEvent::class.java)
    }
}
