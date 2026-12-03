package br.com.conectacampus.data

import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.CampusUser
import br.com.conectacampus.model.ChatMessage
import br.com.conectacampus.model.ChatThread
import br.com.conectacampus.model.ItemKind
import br.com.conectacampus.model.ItemStatus
import br.com.conectacampus.model.Notice
import br.com.conectacampus.model.Profile
import br.com.conectacampus.model.Urgency
import com.google.android.gms.tasks.Task
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.Query
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Realtime Database. Estrutura:
 *
 * items/{itemId}                      publicações (autor escreve; participante escreve só participants/{uid})
 * profiles/{uid}                      perfil público + karma (ranking)
 * users/{uid}/favorites/{itemId}      privados
 * userThreads/{uid}/{threadId}        caixa de conversas de cada pessoa (desnormalizada)
 * messages/{threadId}/{msgId}         mensagens; o threadId contém os uids dos dois membros
 * notices/{uid}/{noticeId}            notificações in-app
 */
class FirebaseRepository(override val me: CampusUser) : CampusRepository {
    private val root: DatabaseReference = FirebaseDatabase.getInstance().reference
    private val listeners = mutableListOf<Pair<Query, ValueEventListener>>()

    private val _items = MutableStateFlow<List<CampusItem>>(emptyList())
    private val _profiles = MutableStateFlow<Map<String, Profile>>(emptyMap())
    private val _favorites = MutableStateFlow<Set<String>>(emptySet())
    private val _threads = MutableStateFlow<List<ChatThread>>(emptyList())
    private val _notices = MutableStateFlow<List<Notice>>(emptyList())

    override val items: StateFlow<List<CampusItem>> = _items
    override val profiles: StateFlow<Map<String, Profile>> = _profiles
    override val favorites: StateFlow<Set<String>> = _favorites
    override val threads: StateFlow<List<ChatThread>> = _threads
    override val notices: StateFlow<List<Notice>> = _notices

    init {
        listen(root.child("items").orderByChild("createdAt").limitToLast(300)) { s ->
            _items.value = s.children.mapNotNull(::toItem).sortedByDescending { it.createdAt }
        }
        listen(root.child("profiles").orderByChild("karma").limitToLast(100)) { s ->
            _profiles.value = s.children.map(::toProfile).associateBy { it.uid }
        }
        listen(root.child("users").child(me.uid).child("favorites")) { s ->
            _favorites.value = s.children.mapNotNull { it.key }.toSet()
        }
        listen(root.child("userThreads").child(me.uid)) { s ->
            _threads.value = s.children.map(::toThread).sortedByDescending { it.updatedAt }
        }
        listen(root.child("notices").child(me.uid).orderByChild("createdAt").limitToLast(50)) { s ->
            _notices.value = s.children.map(::toNotice).sortedByDescending { it.createdAt }
        }
        // Garante que o perfil público existe (contas antigas ou criadas fora do app).
        root.child("profiles").child(me.uid).get().addOnSuccessListener { snap ->
            if (!snap.exists()) snap.ref.setValue(mapOf("name" to me.name, "course" to "", "karma" to 0, "helped" to 0, "focusMinutes" to 0, "streak" to 1))
        }
    }

    private fun listen(query: Query, onData: (DataSnapshot) -> Unit) {
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) = onData(snapshot)
            override fun onCancelled(error: DatabaseError) = Unit
        }
        query.addValueEventListener(l)
        listeners += query to l
    }

    override fun messages(threadId: String): Flow<List<ChatMessage>> = callbackFlow {
        val q = root.child("messages").child(threadId).orderByChild("sentAt").limitToLast(200)
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.children.map(::toMessage).sortedBy { it.sentAt })
            }
            override fun onCancelled(error: DatabaseError) { close(error.toException()) }
        }
        q.addValueEventListener(l)
        awaitClose { q.removeEventListener(l) }
    }

    override suspend fun save(item: CampusItem): String {
        val id = item.id.ifBlank { root.child("items").push().key!! }
        val data = itemToMap(item.copy(id = id, createdAt = item.createdAt.takeIf { it > 0 } ?: System.currentTimeMillis()))
        root.child("items").child(id).setValue(data).await()
        return id
    }

    override suspend fun delete(item: CampusItem) {
        root.child("items").child(item.id).removeValue().await()
    }

    override suspend fun setStatus(item: CampusItem, status: ItemStatus) {
        root.child("items").child(item.id).child("status").setValue(status.name).await()
    }

    override suspend fun join(item: CampusItem): ChatThread {
        root.child("items").child(item.id).child("participants").child(me.uid).setValue(me.name).await()
        val thread = openThread(item, item.authorId, item.authorName)
        send(thread, "Oi! ${item.kind.joinedLabel}: “${item.title}” 🙌")
        notify(item.authorId, item.kind.emoji, "${me.name} respondeu ao seu post", item.title, item.id)
        return thread
    }

    override suspend fun leave(item: CampusItem) {
        root.child("items").child(item.id).child("participants").child(me.uid).removeValue().await()
    }

    override suspend fun toggleFavorite(itemId: String) {
        val ref = root.child("users").child(me.uid).child("favorites").child(itemId)
        if (itemId in _favorites.value) ref.removeValue().await() else ref.setValue(true).await()
    }

    override suspend fun openThread(item: CampusItem, otherId: String, otherName: String): ChatThread {
        val id = CampusRepository.threadId(item.id, me.uid, otherId)
        _threads.value.find { it.id == id }?.let { return it }
        val now = System.currentTimeMillis()
        fun view(otherUid: String, other: String) = mapOf(
            "itemId" to item.id, "itemTitle" to item.title, "itemKind" to item.kind.name,
            "otherId" to otherUid, "otherName" to other, "lastMessage" to "", "updatedAt" to now, "unread" to 0,
        )
        root.updateChildren(
            mapOf(
                "userThreads/${me.uid}/$id" to view(otherId, otherName),
                "userThreads/$otherId/$id" to view(me.uid, me.name),
            ),
        ).await()
        return ChatThread(id, item.id, item.title, item.kind, otherId, otherName, "", now)
    }

    override suspend fun send(thread: ChatThread, text: String) {
        val clean = text.trim().take(1000)
        if (clean.isEmpty()) return
        val msgRef = root.child("messages").child(thread.id).push()
        val now = System.currentTimeMillis()
        root.updateChildren(
            mapOf(
                "messages/${thread.id}/${msgRef.key}" to mapOf("senderId" to me.uid, "text" to clean, "sentAt" to now),
                "userThreads/${me.uid}/${thread.id}/lastMessage" to clean,
                "userThreads/${me.uid}/${thread.id}/updatedAt" to now,
                "userThreads/${thread.otherId}/${thread.id}/lastMessage" to clean,
                "userThreads/${thread.otherId}/${thread.id}/updatedAt" to now,
                "userThreads/${thread.otherId}/${thread.id}/unread" to ServerValue.increment(1),
            ),
        ).await()
    }

    override suspend fun markThreadRead(threadId: String) {
        root.child("userThreads").child(me.uid).child(threadId).child("unread").setValue(0).await()
    }

    override suspend fun addKarma(delta: Int, helped: Int, focusMinutes: Int) {
        val p = "profiles/${me.uid}"
        root.updateChildren(
            mapOf(
                "$p/name" to me.name,
                "$p/karma" to ServerValue.increment(delta.toLong()),
                "$p/helped" to ServerValue.increment(helped.toLong()),
                "$p/focusMinutes" to ServerValue.increment(focusMinutes.toLong()),
            ),
        ).await()
    }

    override suspend fun updateProfile(name: String, course: String) {
        root.child("profiles").child(me.uid).updateChildren(mapOf("name" to name, "course" to course)).await()
    }

    override suspend fun markNoticesRead() {
        val updates = _notices.value.filterNot { it.read }.associate { "notices/${me.uid}/${it.id}/read" to true }
        if (updates.isNotEmpty()) root.updateChildren(updates).await()
    }

    private fun notify(uid: String, icon: String, title: String, body: String, itemId: String) {
        if (uid == me.uid || uid.isBlank()) return
        val ref = root.child("notices").child(uid).push()
        ref.setValue(mapOf("icon" to icon, "title" to title, "body" to body, "itemId" to itemId, "createdAt" to System.currentTimeMillis(), "read" to false))
    }

    override fun close() {
        listeners.forEach { (q, l) -> q.removeEventListener(l) }
        listeners.clear()
    }

    // ------------------------------------------------------------- mapping
    // Mapeamento manual: robusto com data classes imutáveis e fácil de evoluir sem quebrar dados antigos.

    private fun DataSnapshot.str(key: String) = child(key).getValue(String::class.java).orEmpty()
    private fun DataSnapshot.long(key: String) = (child(key).value as? Number)?.toLong() ?: 0L
    private fun DataSnapshot.int(key: String) = (child(key).value as? Number)?.toInt() ?: 0
    private fun DataSnapshot.double(key: String) = (child(key).value as? Number)?.toDouble() ?: 0.0

    private fun toItem(s: DataSnapshot): CampusItem? {
        val id = s.key ?: return null
        if (!s.hasChild("title")) return null
        return CampusItem(
            id = id,
            kind = ItemKind.from(s.str("kind")),
            authorId = s.str("authorId"),
            authorName = s.str("authorName"),
            title = s.str("title"),
            description = s.str("description"),
            location = s.str("location"),
            tags = s.child("tags").children.mapNotNull { it.getValue(String::class.java) },
            createdAt = s.long("createdAt"),
            status = ItemStatus.from(s.str("status")),
            urgency = Urgency.from(s.str("urgency")),
            startsAt = s.long("startsAt"),
            capacity = s.int("capacity"),
            price = s.double("price"),
            origin = s.str("origin"),
            destination = s.str("destination"),
            participants = s.child("participants").children.associate { it.key.orEmpty() to (it.getValue(String::class.java) ?: "") },
        )
    }

    private fun itemToMap(i: CampusItem) = mapOf(
        "id" to i.id, "kind" to i.kind.name, "authorId" to i.authorId, "authorName" to i.authorName,
        "title" to i.title, "description" to i.description, "location" to i.location, "tags" to i.tags,
        "createdAt" to i.createdAt, "status" to i.status.name, "urgency" to i.urgency.name, "startsAt" to i.startsAt,
        "capacity" to i.capacity, "price" to i.price, "origin" to i.origin, "destination" to i.destination,
        "participants" to i.participants,
    )

    private fun toProfile(s: DataSnapshot) = Profile(
        uid = s.key.orEmpty(), name = s.str("name"), course = s.str("course"), karma = s.int("karma"),
        helped = s.int("helped"), focusMinutes = s.int("focusMinutes"), streak = s.int("streak"),
    )

    private fun toThread(s: DataSnapshot) = ChatThread(
        id = s.key.orEmpty(), itemId = s.str("itemId"), itemTitle = s.str("itemTitle"), itemKind = ItemKind.from(s.str("itemKind")),
        otherId = s.str("otherId"), otherName = s.str("otherName"), lastMessage = s.str("lastMessage"),
        updatedAt = s.long("updatedAt"), unread = s.int("unread"),
    )

    private fun toMessage(s: DataSnapshot) = ChatMessage(s.key.orEmpty(), s.str("senderId"), s.str("text"), s.long("sentAt"))

    private fun toNotice(s: DataSnapshot) = Notice(
        s.key.orEmpty(), s.str("icon").ifBlank { "🔔" }, s.str("title"), s.str("body"), s.str("itemId"), s.long("createdAt"),
        s.child("read").getValue(Boolean::class.java) == true,
    )
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { c ->
    addOnSuccessListener { c.resume(it) }
    addOnFailureListener { c.resumeWithException(it) }
}
