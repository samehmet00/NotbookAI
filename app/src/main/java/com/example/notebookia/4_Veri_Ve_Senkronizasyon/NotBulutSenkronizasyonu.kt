package com.example.notebookia._4_Veri_Ve_Senkronizasyon

/** Firestore'a yalnızca boş notları koyar; dış PDF dosyalarını ve PDF notlarını hiç eşitlemez. */
import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.io.IOException

internal class NotBulutSenkronizasyonu(private val context: Context) {
    suspend fun tumNotlariEslestir(local: BelgeVeritabani) {
        val uid = aktifUid() ?: return
        val collection = FirebaseFirestore.getInstance()
            .collection("users").document(uid).collection("notes")
        // Bu cihazdaki bir not yalnızca ilk bağlandığı hesapla eşitlenir.
        val localNotes = local.cloudNotes()
            .filter { ownerUid(it.id) == null || ownerUid(it.id) == uid }
            .associateBy { it.id }
            .toMutableMap()
        val remoteDocs = collection.get().await().documents
        for (remote in remoteDocs) {
            val savedOwner = ownerUid(remote.id)
            if (savedOwner != null && savedOwner != uid) continue
            val localNote = localNotes.remove(remote.id)
            val cloudUpdatedAt = remote.getLong("updatedAtMillis") ?: 0L
            if (localNote == null || cloudUpdatedAt > localNote.updatedAtMillis) {
                local.importCloudNote(download(remote.reference, remote.getLong("chunkCount") ?: 0L))
                setOwner(remote.id, uid)
            } else if (localNote.updatedAtMillis > cloudUpdatedAt) {
                upload(collection.document(localNote.id), localNote)
                setOwner(localNote.id, uid)
            }
        }
        localNotes.values.forEach { note ->
            upload(collection.document(note.id), note)
            setOwner(note.id, uid)
        }
    }

    suspend fun esitlenenNotuYukle(local: BelgeVeritabani, noteId: String) {
        val uid = aktifUid() ?: return
        val owner = ownerUid(noteId)
        if (owner != null && owner != uid) return
        val note = local.cloudNotes().firstOrNull { it.id == noteId } ?: return
        val collection = FirebaseFirestore.getInstance()
            .collection("users").document(uid).collection("notes")
        upload(collection.document(note.id), note)
        setOwner(note.id, uid)
    }

    /** Silme önce bulutta tamamlanır; ağ yoksa çağıran yerel kopyayı silmeden hata alır. */
    suspend fun buluttanSil(noteId: String) {
        val owner = ownerUid(noteId)
        val uid = aktifUid()
        if (uid == null) {
            if (owner != null) throw IOException("Bu notun bulut kopyasını silmek için aynı Google hesabıyla giriş yapın.")
            return
        }
        if (owner != null && owner != uid) {
            throw IOException("Bu not başka bir Google hesabına bağlı. O hesapla giriş yapıp silin.")
        }
        val collection = FirebaseFirestore.getInstance()
            .collection("users").document(uid).collection("notes")
        val noteRef = collection.document(noteId)
        if (!noteRef.get().await().exists()) {
            clearOwner(noteId)
            return
        }
        val chunks = noteRef.collection("chunks").get().await().documents
        chunks.chunked(MAX_BATCH_WRITES).forEach { group ->
            val batch = FirebaseFirestore.getInstance().batch()
            group.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
        noteRef.delete().await()
        clearOwner(noteId)
    }

    private suspend fun upload(
        noteRef: com.google.firebase.firestore.DocumentReference,
        note: CloudNotePayload,
    ) {
        val chunksRef = noteRef.collection("chunks")
        val existing = chunksRef.get().await().documents.associateBy { it.id }
        val parts = note.json.chunked(CHUNK_CHARACTERS)
        require(parts.size <= MAX_CHUNKS) { "Not bulut eşitleme sınırını aşıyor." }

        // Üst belge önce açılır; kurallar alt parçaları yalnızca not sahibi için kabul eder.
        noteRef.set(rootFields(note, 0)).await()
        parts.chunked(MAX_BATCH_WRITES).forEachIndexed { groupIndex, group ->
            val batch = FirebaseFirestore.getInstance().batch()
            group.forEachIndexed { index, part ->
                val absoluteIndex = groupIndex * MAX_BATCH_WRITES + index
                batch.set(chunksRef.document(chunkId(absoluteIndex)), mapOf("text" to part))
            }
            batch.commit().await()
        }
        noteRef.set(rootFields(note, parts.size)).await()
        val obsolete = existing.values.filter { old ->
            val index = old.id.toIntOrNull()
            index == null || index >= parts.size
        }
        obsolete.chunked(MAX_BATCH_WRITES).forEach { group ->
            val batch = FirebaseFirestore.getInstance().batch()
            group.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
    }

    private suspend fun download(
        noteRef: com.google.firebase.firestore.DocumentReference,
        countLong: Long,
    ): CloudNotePayload {
        val count = countLong.toInt()
        if (count !in 1..MAX_CHUNKS) throw IOException("Bulut not parçaları geçersiz.")
        val json = buildString {
            repeat(count) { index ->
                val piece = noteRef.collection("chunks").document(chunkId(index)).get().await()
                    .getString("text") ?: throw IOException("Bulut notunun bir bölümü eksik.")
                append(piece)
            }
        }
        val root = noteRef.get().await()
        return CloudNotePayload(
            id = noteRef.id,
            title = root.getString("title").orEmpty(),
            updatedAtMillis = root.getLong("updatedAtMillis") ?: 0L,
            json = json,
        )
    }

    private fun rootFields(note: CloudNotePayload, chunkCount: Int) = mapOf(
        "kind" to "blank-note",
        "formatVersion" to 1,
        "title" to note.title,
        "updatedAtMillis" to note.updatedAtMillis,
        "chunkCount" to chunkCount,
    )

    private fun chunkId(index: Int) = index.toString().padStart(6, '0')

    private fun ownerUid(noteId: String): String? = prefs.getString(ownerKey(noteId), null)

    private fun setOwner(noteId: String, uid: String) {
        prefs.edit().putString(ownerKey(noteId), uid).apply()
    }

    private fun clearOwner(noteId: String) {
        prefs.edit().remove(ownerKey(noteId)).apply()
    }

    private fun ownerKey(noteId: String) = "note_owner_$noteId"

    private val prefs by lazy {
        context.getSharedPreferences("not_bulut_esitleme", Context.MODE_PRIVATE)
    }

    private fun aktifUid(): String? = runCatching {
        val app = if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        } else {
            FirebaseApp.getInstance()
        }
        app?.let { FirebaseAuth.getInstance(it).currentUser?.uid }
    }.getOrNull()

    private companion object {
        const val CHUNK_CHARACTERS = 180_000
        const val MAX_CHUNKS = 400
        const val MAX_BATCH_WRITES = 450
    }
}
