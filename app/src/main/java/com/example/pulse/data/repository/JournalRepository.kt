package com.example.pulse.data.repository

import com.example.pulse.data.model.JournalNote
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class JournalRepository(
    private val firestore: FirebaseFirestore? = FirestoreProvider.db
) {

    fun getJournalNotesFlow(uid: String): Flow<List<JournalNote>> = callbackFlow {
        if (uid.isBlank() || firestore == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val collRef = firestore.collection("users").document(uid)
            .collection("journal_notes")
            .orderBy("updatedAt", Query.Direction.DESCENDING)

        val listener = collRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val notes = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(JournalNote::class.java)?.copy(id = doc.id)
                }
                trySend(notes)
            } else {
                trySend(emptyList())
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun addJournalNote(uid: String, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (uid.isBlank()) return@withContext Result.failure(Exception("UID tidak boleh kosong"))
        try {
            val words = content.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }.size
            val docRef = db.collection("users").document(uid)
                .collection("journal_notes").document()
            val note = JournalNote(
                id = docRef.id,
                content = content,
                wordCount = words,
                updatedAt = System.currentTimeMillis()
            )
            docRef.set(note).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateJournalNote(uid: String, noteId: String, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (uid.isBlank() || noteId.isBlank()) return@withContext Result.failure(Exception("UID dan NoteId wajib diisi"))
        try {
            val words = content.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }.size
            val updates = mapOf<String, Any>(
                "content" to content,
                "wordCount" to words,
                "updatedAt" to System.currentTimeMillis()
            )
            db.collection("users").document(uid)
                .collection("journal_notes").document(noteId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteJournalNote(uid: String, noteId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (uid.isBlank() || noteId.isBlank()) return@withContext Result.failure(Exception("UID dan NoteId wajib diisi"))
        try {
            db.collection("users").document(uid)
                .collection("journal_notes").document(noteId)
                .delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
