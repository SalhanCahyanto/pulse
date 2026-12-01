package com.example.pulse

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.pulse.data.model.CommunityPost
import com.example.pulse.data.model.DailyActivity
import com.example.pulse.data.model.JournalNote
import com.example.pulse.data.repository.ActivityRepository
import com.example.pulse.data.repository.AuthRepository
import com.example.pulse.data.repository.CommunityRepository
import com.example.pulse.data.repository.JournalRepository
import com.example.pulse.data.repository.UserRepository
import com.example.pulse.data.sensor.FitnessCalculator
import com.example.pulse.data.sensor.StepSensorManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Data Class terpusat untuk menyimpan seluruh state data pengguna, sensor, metrik real-time, & streak
data class UserProfileUiState(
    val uid: String = "",
    val fullName: String = "Naip",
    val email: String = "naip@sora.io",
    val photoUri: String = "",
    val birthDate: String = "18 / 05 / 1996",
    val gender: String = "Male",
    val heightCm: String = "175",
    val weightKg: String = "62",
    val dailyStepGoal: Int = 10000,
    val dailyCalorieGoal: Int = 450,
    val todaySteps: Int = 0,
    val todayDistanceKm: Double = 0.0,
    val todayCaloriesKcal: Int = 0,
    val todayActiveMinutes: Int = 0,
    val restingCaloriesKcal: Int = 1550,
    val bmi: Double = 20.2,
    val bmiCategory: String = "Normal (Ideal)",
    val userXp: Int = 11000,
    val userLevel: Int = 12,
    val streakDays: Int = 3,
    val hasTriggeredGoalNotificationToday: Boolean = false,
    val allActivities: List<DailyActivity> = emptyList(),
    val journalNotes: List<JournalNote> = emptyList(),
    val communityPosts: List<CommunityPost> = emptyList()
) {
    val latestCommunityPost: CommunityPost?
        get() = communityPosts.firstOrNull()
}

// ViewModel terpusat untuk mengelola state UI, sensor langkah, Firestore Repositories, & statistik real-time
class PulseViewModel(
    application: Application,
    val authRepository: AuthRepository = AuthRepository(),
    val userRepository: UserRepository = UserRepository(),
    val activityRepository: ActivityRepository = ActivityRepository(),
    val journalRepository: JournalRepository = JournalRepository(),
    val communityRepository: CommunityRepository = CommunityRepository()
) : AndroidViewModel(application) {

    private val stepSensorManager = StepSensorManager(application)

    private val _uiState = MutableStateFlow(UserProfileUiState())
    val uiState: StateFlow<UserProfileUiState> = _uiState.asStateFlow()

    private var userCollectionJobs: MutableList<Job> = mutableListOf()

    init {
        // Load hari ini langkah dari SharedPreferences agar tidak 0 secara lokal
        val initialTodaySteps = stepSensorManager.loadTodaySteps()
        if (initialTodaySteps > 0) {
            updateTodaySteps(initialTodaySteps)
        }

        // Amati status autentikasi dan muat data pengguna dari Firestore
        val currentUid = authRepository.currentUid
        if (!currentUid.isNullOrBlank()) {
            observeUserData(currentUid)
        }

        // Amati Feed Komunitas Global Real-time
        viewModelScope.launch {
            communityRepository.getCommunityPostsFlow().collectLatest { posts ->
                _uiState.update { it.copy(communityPosts = posts) }
            }
        }

        // Mengamati Sensor Langkah Real-time
        viewModelScope.launch {
            stepSensorManager.stepCountState.collectLatest { stepsFromSensor ->
                if (stepsFromSensor >= 0) {
                    updateTodaySteps(stepsFromSensor)
                }
            }
        }

        stepSensorManager.startListening()
    }

    fun observeUserData(uid: String) {
        userCollectionJobs.forEach { it.cancel() }
        userCollectionJobs.clear()

        _uiState.update { it.copy(uid = uid) }

        // 1. Memuat Profile dari Firestore
        val profileJob = viewModelScope.launch {
            userRepository.getUserProfileFlow(uid).collectLatest { profile ->
                if (profile != null) {
                    val age = FitnessCalculator.calculateAge(profile.birthDate)
                    val height = profile.heightCm.toDouble()
                    val weight = profile.weightKg
                    val bmr = FitnessCalculator.calculateRestingCalories(weight, height, age, profile.gender)
                    val bmi = FitnessCalculator.calculateBmi(height, weight)
                    val bmiCategory = FitnessCalculator.getBmiCategory(bmi)

                    _uiState.update { currentState ->
                        currentState.copy(
                            uid = profile.uid,
                            fullName = profile.fullName,
                            email = profile.email,
                            photoUri = profile.photoUri,
                            birthDate = profile.birthDate,
                            gender = profile.gender,
                            heightCm = profile.heightCm.toString(),
                            weightKg = if (profile.weightKg % 1.0 == 0.0) profile.weightKg.toInt().toString() else profile.weightKg.toString(),
                            dailyStepGoal = profile.dailyStepGoal,
                            dailyCalorieGoal = profile.dailyCalorieGoal,
                            restingCaloriesKcal = bmr,
                            bmi = bmi,
                            bmiCategory = bmiCategory
                        )
                    }
                    recalculateMetricsForSteps(_uiState.value.todaySteps)
                }
            }
        }
        userCollectionJobs.add(profileJob)

        // 2. Memuat Riwayat Aktivitas Harian dari Firestore
        val activityJob = viewModelScope.launch {
            activityRepository.getAllDailyActivitiesFlow(uid).collectLatest { activities ->
                val calculatedStreak = calculateStreak(activities)
                val todayDate = getTodayDateString()
                val todayAct = activities.find { it.dateKey == todayDate }

                val steps = todayAct?.steps ?: _uiState.value.todaySteps
                val dist = todayAct?.distanceKm ?: _uiState.value.todayDistanceKm
                val cal = todayAct?.caloriesKcal ?: _uiState.value.todayCaloriesKcal
                val min = todayAct?.activeMinutes ?: _uiState.value.todayActiveMinutes

                _uiState.update { currentState ->
                    currentState.copy(
                        allActivities = activities,
                        streakDays = calculatedStreak,
                        todaySteps = steps,
                        todayDistanceKm = dist,
                        todayCaloriesKcal = cal,
                        todayActiveMinutes = min
                    )
                }
            }
        }
        userCollectionJobs.add(activityJob)

        // 3. Memuat Catatan Jurnal dari Firestore
        val journalJob = viewModelScope.launch {
            journalRepository.getJournalNotesFlow(uid).collectLatest { notes ->
                _uiState.update { currentState ->
                    currentState.copy(journalNotes = notes)
                }
            }
        }
        userCollectionJobs.add(journalJob)
    }

    override fun onCleared() {
        super.onCleared()
        stepSensorManager.stopListening()
    }

    // Mengubah jumlah langkah hari ini & menghitung ulang jarak, kalori, XP, menit aktif, & hourlySteps
    fun updateTodaySteps(steps: Int) {
        val height = _uiState.value.heightCm.toDoubleOrNull() ?: 175.0
        val weight = _uiState.value.weightKg.toDoubleOrNull() ?: 62.0
        val gender = _uiState.value.gender

        val distanceKm = FitnessCalculator.calculateDistanceKm(steps, height, gender)
        val activeCalories = FitnessCalculator.calculateActiveCalories(steps, weight, height, gender)
        val activeMinutes = FitnessCalculator.calculateActiveMinutes(steps)
        val xp = FitnessCalculator.calculateUserXp(steps, _uiState.value.streakDays)
        val level = FitnessCalculator.calculateUserLevel(xp)

        // Cek Pemicu Notifikasi Goal Achieved 100%
        if (steps >= _uiState.value.dailyStepGoal && !_uiState.value.hasTriggeredGoalNotificationToday && _uiState.value.dailyStepGoal > 0) {
            com.example.pulse.util.NotificationHelper.showGoalAchievedNotification(
                context = getApplication(),
                userName = _uiState.value.fullName,
                goalType = "Langkah"
            )
        }

        val currentHourKey = SimpleDateFormat("HH:00", Locale.getDefault()).format(Date())
        val todayDate = getTodayDateString()

        val existingTodayAct = _uiState.value.allActivities.find { it.dateKey == todayDate }
        val updatedHourlySteps = (existingTodayAct?.hourlySteps ?: emptyMap()).toMutableMap()
        updatedHourlySteps[currentHourKey] = steps

        _uiState.update { currentState ->
            currentState.copy(
                todaySteps = steps,
                todayDistanceKm = distanceKm,
                todayCaloriesKcal = activeCalories,
                todayActiveMinutes = activeMinutes,
                userXp = xp,
                userLevel = level,
                hasTriggeredGoalNotificationToday = steps >= currentState.dailyStepGoal && currentState.dailyStepGoal > 0
            )
        }

        val uid = _uiState.value.uid
        if (uid.isNotBlank()) {
            viewModelScope.launch {
                val activity = DailyActivity(
                    dateKey = todayDate,
                    steps = steps,
                    distanceKm = distanceKm,
                    caloriesKcal = activeCalories,
                    restingKcal = _uiState.value.restingCaloriesKcal,
                    activeMinutes = activeMinutes,
                    hourlySteps = updatedHourlySteps
                )
                activityRepository.saveDailyActivity(uid, activity)
            }
        }
    }

    private fun recalculateMetricsForSteps(steps: Int) {
        val height = _uiState.value.heightCm.toDoubleOrNull() ?: 175.0
        val weight = _uiState.value.weightKg.toDoubleOrNull() ?: 62.0
        val gender = _uiState.value.gender

        val distanceKm = FitnessCalculator.calculateDistanceKm(steps, height, gender)
        val activeCalories = FitnessCalculator.calculateActiveCalories(steps, weight, height, gender)
        val activeMinutes = FitnessCalculator.calculateActiveMinutes(steps)

        _uiState.update { currentState ->
            currentState.copy(
                todayDistanceKm = distanceKm,
                todayCaloriesKcal = activeCalories,
                todayActiveMinutes = activeMinutes
            )
        }
    }

    // Mode Demo / Simulasi: Menambah +500 langkah secara instan
    fun addSimulatedSteps(additionalSteps: Int = 500) {
        val newSteps = stepSensorManager.addSimulatedSteps(additionalSteps)
        updateTodaySteps(newSteps)
    }

    // Reset langkah simulasi untuk pengujian emulator
    fun resetSimulatedSteps() {
        val newSteps = stepSensorManager.resetSimulatedSteps()
        updateTodaySteps(newSteps)
    }

    // Memperbarui profil pengguna
    fun updateProfile(fullName: String, email: String) {
        val uid = _uiState.value.uid
        if (uid.isBlank()) return
        viewModelScope.launch {
            userRepository.updateProfile(uid, fullName, email)
        }
    }

    // Memperbarui foto profil
    fun updatePhotoUri(photoUri: String) {
        val uid = _uiState.value.uid
        if (uid.isBlank()) return
        _uiState.update { it.copy(photoUri = photoUri) }
        viewModelScope.launch {
            userRepository.updatePhotoUri(uid, photoUri)
        }
    }

    // Memperbarui detail kesehatan (Tanggal Lahir, Gender, Tinggi, Berat)
    fun updateHealthDetails(birthDate: String, gender: String, heightCm: String, weightKg: String) {
        val uid = _uiState.value.uid.ifBlank { authRepository.currentUid ?: "" }
        val heightInt = heightCm.toIntOrNull() ?: 175
        val weightDouble = weightKg.toDoubleOrNull() ?: 62.0

        _uiState.update { currentState ->
            currentState.copy(
                birthDate = birthDate,
                gender = gender,
                heightCm = heightCm,
                weightKg = weightKg
            )
        }

        if (uid.isNotBlank()) {
            viewModelScope.launch {
                userRepository.updateHealthDetails(uid, birthDate, gender, heightInt, weightDouble)
            }
        }
    }

    // Memperbarui target kalori harian
    fun updateMoveGoal(calorieGoal: Int) {
        val uid = _uiState.value.uid
        _uiState.update { it.copy(dailyCalorieGoal = calorieGoal) }
        if (uid.isNotBlank()) {
            viewModelScope.launch {
                userRepository.updateMoveGoal(uid, calorieGoal)
            }
        }
    }

    // Memperbarui target langkah harian
    fun updateStepGoal(stepGoal: Int) {
        val uid = _uiState.value.uid
        _uiState.update { it.copy(dailyStepGoal = stepGoal) }
        if (uid.isNotBlank()) {
            viewModelScope.launch {
                userRepository.updateStepGoal(uid, stepGoal)
            }
        }
    }

    // Ganti Password via AuthRepository
    suspend fun updatePassword(currentPass: String, newPass: String): Result<Unit> {
        return authRepository.updatePassword(currentPass, newPass)
    }

    // Menambah catatan jurnal harian baru
    fun addJournalNote(content: String) {
        val uid = _uiState.value.uid
        if (uid.isBlank()) return
        viewModelScope.launch {
            journalRepository.addJournalNote(uid, content)
        }
    }

    // Menghapus catatan jurnal harian dari Firestore
    fun deleteJournalNote(id: String) {
        val uid = _uiState.value.uid
        if (uid.isBlank()) return
        viewModelScope.launch {
            journalRepository.deleteJournalNote(uid, id)
        }
    }

    // Hapus Postingan Komunitas
    fun deleteCommunityPost(postId: String) {
        viewModelScope.launch {
            communityRepository.deleteCommunityPost(postId)
        }
    }

    // Toggle Like Postingan Komunitas
    fun toggleLikePost(postId: String, isLiked: Boolean) {
        val uid = _uiState.value.uid.ifBlank { authRepository.currentUid ?: "" }
        if (uid.isBlank()) return
        viewModelScope.launch {
            communityRepository.toggleLikePost(postId, uid, isLiked)
        }
    }

    // Sign Out
    fun signOut() {
        authRepository.signOut()
        userCollectionJobs.forEach { it.cancel() }
        userCollectionJobs.clear()
        _uiState.value = UserProfileUiState()
    }

    // Hitung streak hari berturut-turut
    private fun calculateStreak(activities: List<DailyActivity>): Int {
        if (activities.isEmpty()) return 3 // Default fallback
        val activityMap = activities.associateBy { it.dateKey }
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance()
        var streak = 0

        for (i in 0..30) {
            val dateStr = sdf.format(cal.time)
            val act = activityMap[dateStr]
            if (act != null && act.steps > 0) {
                streak++
            } else if (i == 0) {
                // Hari ini belum ada langkah, lanjut cek hari kemarin
            } else {
                break
            }
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak.coerceAtLeast(1)
    }

    private fun getTodayDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }
}

// Factory untuk membuat PulseViewModel dengan Application context
class PulseViewModelFactory(
    private val application: Application
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PulseViewModel::class.java)) {
            return PulseViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
