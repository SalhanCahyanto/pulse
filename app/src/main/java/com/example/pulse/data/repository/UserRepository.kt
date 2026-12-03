package com.example.pulse.data.repository

import android.content.Context
import android.content.SharedPreferences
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
    private val firestore: FirebaseFirestore? = FirestoreProvider.db,
    private val context: Context? = null
) {
    
    private fun getPrefs(uid: String): SharedPreferences? {
        if (context == null || uid.isBlank()) return null
        return context.getSharedPreferences("sora_profile_cache_$uid", Context.MODE_PRIVATE)
    }

    fun getCachedProfile(uid: String): UserProfile? {
        val prefs = getPrefs(uid) ?: return null
        if (!prefs.contains("fullName")) return null
        
        return UserProfile(
            uid = uid,
            fullName = prefs.getString("fullName", "") ?: "",
            email = prefs.getString("email", "") ?: "",
            photoUri = prefs.getString("photoUri", "") ?: "",
            photoBase64 = prefs.getString("photoBase64", "") ?: "",
            birthDate = prefs.getString("birthDate", "") ?: "",
            gender = prefs.getString("gender", "Male") ?: "Male",
            heightCm = prefs.getInt("heightCm", 175),
            weightKg = prefs.getFloat("weightKg", 62f).toDouble(),
            dailyStepGoal = prefs.getInt("dailyStepGoal", 10000),
            dailyCalorieGoal = prefs.getInt("dailyCalorieGoal", 450)
        )
    }

    private fun saveToCache(profile: UserProfile) {
        val prefs = getPrefs(profile.uid) ?: return
        prefs.edit()
            .putString("fullName", profile.fullName)
            .putString("email", profile.email)
            .putString("photoUri", profile.photoUri)
            .putString("photoBase64", profile.photoBase64)
            .putString("birthDate", profile.birthDate)
            .putString("gender", profile.gender)
            .putInt("heightCm", profile.heightCm)
            .putFloat("weightKg", profile.weightKg.toFloat())
            .putInt("dailyStepGoal", profile.dailyStepGoal)
            .putInt("dailyCalorieGoal", profile.dailyCalorieGoal)
            .apply()
    }

    fun getUserProfileFlow(uid: String): Flow<UserProfile?> = callbackFlow {
        if (uid.isBlank() || firestore == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        
        val cached = getCachedProfile(uid)
        if (cached != null) {
            trySend(cached)
        }
        
        val docRef = firestore.collection("users").document(uid)
        val listener = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                if (cached == null) trySend(null)
                return@addSnapshotListener
            }
            if (snapshot != null && snapshot.exists()) {
                val profile = snapshot.toObject(UserProfile::class.java)
                if (profile != null) {
                    saveToCache(profile)
                    trySend(profile)
                }
            } else {
                if (cached == null) trySend(null)
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun getUserProfile(uid: String): UserProfile? = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext null
        if (uid.isBlank()) return@withContext null
        try {
            val snapshot = db.collection("users").document(uid).get().await()
            val profile = snapshot.toObject(UserProfile::class.java)
            if (profile != null) saveToCache(profile)
            profile
        } catch (_: Exception) {
            getCachedProfile(uid)
        }
    }

    suspend fun saveUserProfile(profile: UserProfile): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (profile.uid.isBlank()) return@withContext Result.failure(Exception("UID tidak boleh kosong"))
        try {
            saveToCache(profile)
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
            val prefs = getPrefs(uid)
            prefs?.edit()?.putString("fullName", fullName)?.putString("email", email)?.apply()
            
            val updates = mapOf(
                "fullName" to fullName,
                "email" to email
            )
            db.collection("users").document(uid).update(updates).await()
            
            updateCommunityAuthorInfo(db, uid, fullName, null)
            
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
            val prefs = getPrefs(uid)
            prefs?.edit()
                ?.putString("birthDate", birthDate)
                ?.putString("gender", gender)
                ?.putInt("heightCm", heightCm)
                ?.putFloat("weightKg", weightKg.toFloat())
                ?.apply()
                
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
            val prefs = getPrefs(uid)
            prefs?.edit()?.putInt("dailyCalorieGoal", calorieGoal)?.apply()
            
            val updates = mapOf("dailyCalorieGoal" to calorieGoal)
            db.collection("users").document(uid).set(updates, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateStepGoal(stepGoal: Int, uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (uid.isBlank()) return@withContext Result.failure(Exception("UID tidak boleh kosong"))
        try {
            val prefs = getPrefs(uid)
            prefs?.edit()?.putInt("dailyStepGoal", stepGoal)?.apply()
            
            val updates = mapOf("dailyStepGoal" to stepGoal)
            db.collection("users").document(uid).set(updates, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePhotoUri(uid: String, photoUri: String, photoBase64: String): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (uid.isBlank()) return@withContext Result.failure(Exception("UID tidak boleh kosong"))
        try {
            val prefs = getPrefs(uid)
            prefs?.edit()?.putString("photoUri", photoUri)?.putString("photoBase64", photoBase64)?.apply()
            
            val updates = mapOf(
                "photoUri" to photoUri,
                "photoBase64" to photoBase64
            )
            db.collection("users").document(uid).set(updates, SetOptions.merge()).await()
            
            updateCommunityAuthorInfo(db, uid, null, photoBase64)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private suspend fun updateCommunityAuthorInfo(db: FirebaseFirestore, uid: String, newName: String?, newPhoto: String?) {
        try {
            val posts = db.collection("community_posts").whereEqualTo("authorId", uid).get().await()
            if (!posts.isEmpty) {
                val batch = db.batch()
                posts.documents.forEach { doc ->
                    if (newName != null) {
                        batch.update(doc.reference, "authorName", newName)
                    }
                    if (newPhoto != null) {
                        batch.update(doc.reference, "authorPhotoBase64", newPhoto)
                    }
                }
                batch.commit().await()
            }
        } catch (_: Exception) { }
    }
}
