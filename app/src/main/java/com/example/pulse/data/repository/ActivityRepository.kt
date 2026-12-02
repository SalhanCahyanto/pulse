package com.example.pulse.data.repository

import com.example.pulse.data.model.DailyActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class ActivityRepository(
    private val firestore: FirebaseFirestore? = FirestoreProvider.db
) {

    fun getDailyActivityFlow(uid: String, dateKey: String): Flow<DailyActivity?> = callbackFlow {
        if (uid.isBlank() || dateKey.isBlank() || firestore == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val docRef = firestore.collection("users").document(uid)
            .collection("daily_activities").document(dateKey)
        val listener = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(null)
                return@addSnapshotListener
            }
            if (snapshot != null && snapshot.exists()) {
                val act = snapshot.toObject(DailyActivity::class.java)
                trySend(act)
            } else {
                trySend(null)
            }
        }
        awaitClose { listener.remove() }
    }

    fun getAllDailyActivitiesFlow(uid: String): Flow<List<DailyActivity>> = callbackFlow {
        if (uid.isBlank() || firestore == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val collRef = firestore.collection("users").document(uid)
            .collection("daily_activities")
        val listener = collRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val activities = snapshot.documents.mapNotNull { it.toObject(DailyActivity::class.java) }
                trySend(activities)
            } else {
                trySend(emptyList())
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun saveDailyActivity(uid: String, activity: DailyActivity): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (uid.isBlank() || activity.dateKey.isBlank()) return@withContext Result.failure(Exception("UID dan DateKey wajib diisi"))
        try {
            db.collection("users").document(uid)
                .collection("daily_activities").document(activity.dateKey)
                .set(activity, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
