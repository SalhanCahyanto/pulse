package com.example.pulse.data.repository

import com.example.pulse.data.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class UserRepository(
    private val firestore: FirebaseFirestore? = FirestoreProvider.db
) {

    fun getUserProfileFlow(uid: String): Flow<UserProfile?> = callbackFlow {
        if (uid.isBlank() || firestore == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val docRef = firestore.collection("users").document(uid)
        val listener = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(null)
                return@addSnapshotListener
            }
            if (snapshot != null && snapshot.exists()) {
                val profile = snapshot.toObject(UserProfile::class.java)
                trySend(profile)
            } else {
                trySend(null)
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun getUserProfile(uid: String): UserProfile? = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext null
        if (uid.isBlank()) return@withContext null
        try {
            val snapshot = db.collection("users").document(uid).get().await()
            snapshot.toObject(UserProfile::class.java)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveUserProfile(profile: UserProfile): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (profile.uid.isBlank()) return@withContext Result.failure(Exception("UID tidak boleh kosong"))
        try {
            db.collection("users").document(profile.uid)
                .set(profile, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProfile(uid: String, fullName: String, email: String): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (uid.isBlank()) return@withContext Result.failure(Exception("UID tidak boleh kosong"))
        try {
            val updates = mapOf(
                "fullName" to fullName,
                "email" to email
            )
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setUserPresence(uid: String, isOnline: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (uid.isBlank()) return@withContext Result.failure(Exception("UID tidak boleh kosong"))
        try {
            val updates = mapOf<String, Any>(
                "isOnline" to isOnline,
                "lastActiveAt" to System.currentTimeMillis()
            )
            db.collection("users").document(uid).set(updates, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateHealthDetails(
        uid: String,
        birthDate: String,
        gender: String,
        heightCm: Int,
        weightKg: Double
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (uid.isBlank()) return@withContext Result.failure(Exception("UID tidak boleh kosong"))
        try {
            val updates = mapOf<String, Any>(
                "birthDate" to birthDate,
                "gender" to gender,
                "heightCm" to heightCm,
                "weightKg" to weightKg
            )
            db.collection("users").document(uid).set(updates, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateMoveGoal(uid: String, calorieGoal: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (uid.isBlank()) return@withContext Result.failure(Exception("UID tidak boleh kosong"))
        try {
            db.collection("users").document(uid)
                .update("dailyCalorieGoal", calorieGoal).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateStepGoal(stepGoal: Int, uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (uid.isBlank()) return@withContext Result.failure(Exception("UID tidak boleh kosong"))
        try {
            db.collection("users").document(uid)
                .update("dailyStepGoal", stepGoal).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePhotoUri(uid: String, photoUri: String): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (uid.isBlank()) return@withContext Result.failure(Exception("UID tidak boleh kosong"))
        try {
            db.collection("users").document(uid)
                .update("photoUri", photoUri).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
