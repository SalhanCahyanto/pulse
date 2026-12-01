package com.example.pulse.data.repository

import com.example.pulse.data.model.UserProfile
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val userRepository: UserRepository = UserRepository()
) {

    val currentUser: FirebaseUser?
        get() = auth.currentUser

    val currentUid: String?
        get() = auth.currentUser?.uid

    // Sign In dengan Email & Password
    suspend fun signInWithEmail(emailInput: String, passwordInput: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            auth.signInWithEmailAndPassword(emailInput, passwordInput).await()
            Result.success(Unit)
        } catch (e: FirebaseAuthInvalidUserException) {
            Result.failure(Exception("Akun tidak ditemukan. Silakan periksa kembali email Anda atau daftar akun baru."))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("Email atau password salah. Silakan coba lagi."))
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Gagal masuk. Periksa koneksi atau input Anda."))
        }
    }

    // Sign Up (Pendaftaran Akun Baru)
    suspend fun signUpWithEmail(emailInput: String, passwordInput: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val authResult = auth.createUserWithEmailAndPassword(emailInput, passwordInput).await()
            val user = authResult.user
            if (user != null) {
                val defaultName = emailInput.substringBefore("@").replaceFirstChar { it.uppercase() }
                val initialProfile = UserProfile(
                    uid = user.uid,
                    fullName = defaultName,
                    email = emailInput,
                    dailyStepGoal = 10000,
                    dailyCalorieGoal = 450
                )
                userRepository.saveUserProfile(initialProfile)
                Result.success(user.uid)
            } else {
                Result.failure(Exception("Gagal membuat akun baru."))
            }
        } catch (e: FirebaseAuthUserCollisionException) {
            Result.failure(Exception("Email ini sudah terdaftar. Silakan gunakan email lain atau masuk ke akun Anda."))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("Format email tidak valid atau password terlalu lemah."))
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Gagal mendaftar akun baru."))
        }
    }

    // Reset Password via Email
    suspend fun resetPassword(emailInput: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            auth.sendPasswordResetEmail(emailInput).await()
            Result.success("Instruksi reset password telah dikirim ke $emailInput")
        } catch (e: FirebaseAuthInvalidUserException) {
            Result.failure(Exception("Email tidak terdaftar dalam sistem."))
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Gagal mengirimkan email reset password."))
        }
    }

    // Ganti Password dengan Re-authentication
    suspend fun updatePassword(currentPassword: String, newPassword: String): Result<Unit> = withContext(Dispatchers.IO) {
        val user = auth.currentUser ?: return@withContext Result.failure(Exception("Pengguna belum masuk."))
        val email = user.email ?: return@withContext Result.failure(Exception("Email tidak ditemukan."))
        try {
            val credential = EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(credential).await()
            user.updatePassword(newPassword).await()
            Result.success(Unit)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("Password lama yang Anda masukkan salah."))
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Gagal memperbarui password."))
        }
    }

    // Sign Out
    fun signOut() {
        auth.signOut()
    }
}
