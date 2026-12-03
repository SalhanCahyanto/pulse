package com.example.pulse

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.pulse.data.model.CommunityNotificationItem
import com.example.pulse.data.model.CommunityPost
import com.example.pulse.data.model.DailyActivity
import com.example.pulse.data.model.JournalNote
import com.example.pulse.data.repository.ActivityRepository
import com.example.pulse.data.repository.AuthRepository
import com.example.pulse.data.repository.CommunityRepository
import com.example.pulse.data.repository.JournalRepository
import com.example.pulse.data.repository.UserRepository
import com.example.pulse.data.sensor.FitnessCalculator
import com.example.pulse.data.sensor.LocationTrackingManager
import com.example.pulse.data.sensor.StepSensorManager
import com.example.pulse.data.sensor.WorkoutSessionState
import com.example.pulse.util.NotificationHelper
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
    val fullName: String = "",
    val email: String = "",
    val photoUri: String = "",
    val photoBase64: String = "",
    val birthDate: String = "",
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
    val bmi: Double = 0.0,
    val bmiCategory: String = "Normal",
    val userXp: Int = 0,
    val userLevel: Int = 1,
    val streakDays: Int = 0,
    val onlineUsersCount: Int = 1,
    val communityNotifications: List<CommunityNotificationItem> = emptyList(),
    val unreadNotificationsCount: Int = 0,
    val hasTriggeredGoalNotificationToday: Boolean = false,
    val allActivities: List<DailyActivity> = emptyList(),
    val journalNotes: List<JournalNote> = emptyList(),
    val communityPosts: List<CommunityPost> = emptyList(),
    val workoutSession: WorkoutSessionState = WorkoutSessionState(),
    val lastCompletedSession: WorkoutSessionState? = null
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

    private val stepSensorManager = StepSensorManager.getInstance(application)
    private val locationTrackingManager = LocationTrackingManager(application)

    private val _uiState = MutableStateFlow(UserProfileUiState())
    val uiState: StateFlow<UserProfileUiState> = _uiState.asStateFlow()

    private val _activeUid = MutableStateFlow<String?>(authRepository.currentUid)

    private var userCollectionJobs: MutableList<Job> = mutableListOf()
    private var communityJobs: MutableList<Job> = mutableListOf()

    private val knownLikesMap = mutableMapOf<String, Set<String>>()
    private val knownCommentsCountMap = mutableMapOf<String, Int>()
    private var isInitialCommunityLoad = true

    init {
        try {
            com.google.firebase.auth.FirebaseAuth.getInstance().addAuthStateListener { firebaseAuth ->
                val newUid = firebaseAuth.currentUser?.uid
                _activeUid.value = newUid
            }
        } catch (_: Exception) {
            _activeUid.value = authRepository.currentUid
        }

        viewModelScope.launch {
            _activeUid.collectLatest { uid ->
                if (uid.isNullOrBlank()) {
                    handleUserLoggedOut()
                } else {
                    handleUserLoggedIn(uid)
                }
            }
        }

        viewModelScope.launch {
            stepSensorManager.stepCountState.collectLatest { stepsFromSensor ->
                if (_uiState.value.uid.isNotBlank() && stepsFromSensor >= 0) {
                    updateTodaySteps(stepsFromSensor)
                }
            }
        }

        viewModelScope.launch {
            locationTrackingManager.sessionState.collectLatest { session ->
                _uiState.update { it.copy(workoutSession = session) }
            }
        }

        stepSensorManager.startListening()
    }

    private fun handleUserLoggedOut() {
        val oldUid = _uiState.value.uid
        if (oldUid.isNotBlank()) {
            viewModelScope.launch {
                userRepository.setUserPresence(oldUid, false)
            }
        }
        userCollectionJobs.forEach { it.cancel() }
        userCollectionJobs.clear()
        communityJobs.forEach { it.cancel() }
        communityJobs.clear()

        knownLikesMap.clear()
        knownCommentsCountMap.clear()
        isInitialCommunityLoad = true

        stepSensorManager.resetUserSensorState()
        _uiState.value = UserProfileUiState()
    }

    private fun handleUserLoggedIn(uid: String) {
        userCollectionJobs.forEach { it.cancel() }
        userCollectionJobs.clear()
        communityJobs.forEach { it.cancel() }
        communityJobs.clear()

        knownLikesMap.clear()
        knownCommentsCountMap.clear()
        isInitialCommunityLoad = true

        stepSensorManager.onUserAuthenticated(uid)
        _uiState.update { UserProfileUiState(uid = uid) }

        viewModelScope.launch {
            userRepository.setUserPresence(uid, true)
        }

        val communityPostsJob = viewModelScope.launch {
            communityRepository.getCommunityPostsFlow().collectLatest { posts ->
                val currentUid = _uiState.value.uid
                if (currentUid.isNotBlank()) {
                    val userPosts = posts.filter { it.authorId == currentUid }

                    if (isInitialCommunityLoad) {
                        userPosts.forEach { post ->
                            knownLikesMap[post.id] = post.likedBy.toSet()
                            knownCommentsCountMap[post.id] = post.commentsCount
                        }
                        if (userPosts.isNotEmpty()) {
                            isInitialCommunityLoad = false
                        }
                    } else {
                        userPosts.forEach { post ->
                            val prevLikes = knownLikesMap[post.id] ?: post.likedBy.toSet()
                            val prevCommentsCount = knownCommentsCountMap[post.id] ?: post.commentsCount

                            val newLikerId = post.lastLikerId
                            if (post.likedBy.size > prevLikes.size && newLikerId.isNotBlank() && newLikerId != currentUid && !prevLikes.contains(newLikerId)) {
                                val likerName = post.lastLikerName.ifBlank { "Seseorang" }
                                val title = "🔥 Aktivitas Baru di Postinganmu"
                                val msg = "$likerName menyukai postinganmu!"

                                NotificationHelper.showCommunityResponseNotification(
                                    context = getApplication(),
                                    title = title,
                                    message = msg
                                )

                                val notifItem = CommunityNotificationItem(
                                    postId = post.id,
                                    message = msg,
                                    timeText = "Just now"
                                )
                                addCommunityNotification(notifItem)
                            }

                            val commentAuthorId = post.lastCommentAuthorId
                            if (post.commentsCount > prevCommentsCount && commentAuthorId.isNotBlank() && commentAuthorId != currentUid) {
                                val authorName = post.lastCommentAuthorName.ifBlank { "Seseorang" }
                                val commentText = post.lastCommentText
                                val title = "💬 Komentar Baru"
                                val msg = "$authorName mengomentari: \"$commentText\""

                                NotificationHelper.showCommunityResponseNotification(
                                    context = getApplication(),
                                    title = title,
                                    message = msg
                                )

                                val notifItem = CommunityNotificationItem(
                                    postId = post.id,
                                    message = msg,
                                    timeText = "Just now"
                                )
                                addCommunityNotification(notifItem)
                            }

                            knownLikesMap[post.id] = post.likedBy.toSet()
                            knownCommentsCountMap[post.id] = post.commentsCount
                        }
                    }
                }
                _uiState.update { it.copy(communityPosts = posts) }
            }
        }
        communityJobs.add(communityPostsJob)

        val onlineUsersJob = viewModelScope.launch {
            communityRepository.getOnlineUsersCountFlow().collectLatest { count ->
                _uiState.update { it.copy(onlineUsersCount = count) }
            }
        }
        communityJobs.add(onlineUsersJob)

        observeUserData(uid)
    }

    private fun addCommunityNotification(item: CommunityNotificationItem) {
        _uiState.update { currentState ->
            val updatedList = listOf(item) + currentState.communityNotifications
            val unreadCount = updatedList.count { it.isUnread }
            currentState.copy(
                communityNotifications = updatedList,
                unreadNotificationsCount = unreadCount
            )
        }
    }

    fun markCommunityNotificationsAsRead() {
        _uiState.update { currentState ->
            val updatedList = currentState.communityNotifications.map { it.copy(isUnread = false) }
            currentState.copy(
                communityNotifications = updatedList,
                unreadNotificationsCount = 0
            )
        }
    }

    fun refreshSensorAndSync() {
        val uid = _uiState.value.uid.ifBlank { authRepository.currentUid ?: "" }
        if (uid.isNotBlank()) {
            stepSensorManager.onUserAuthenticated(uid)
            val currentSensorSteps = stepSensorManager.stepCountState.value
            val currentUiSteps = _uiState.value.todaySteps
            val finalSteps = maxOf(currentSensorSteps, currentUiSteps)
            stepSensorManager.syncTodaySteps(uid, finalSteps)
            observeUserData(uid)
        } else {
            stepSensorManager.refreshListener()
        }
    }

    fun refreshSensorListener() {
        stepSensorManager.refreshListener()
    }

    fun observeUserData(uid: String) {
        if (uid.isBlank()) return

        userCollectionJobs.forEach { it.cancel() }
        userCollectionJobs.clear()

        _uiState.update { it.copy(uid = uid) }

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
                            photoBase64 = profile.photoBase64,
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
                    if (_uiState.value.todaySteps > 0) {
                        recalculateMetricsForSteps(_uiState.value.todaySteps)
                    }
                }
            }
        }
        userCollectionJobs.add(profileJob)

        val activityJob = viewModelScope.launch {
            activityRepository.getAllDailyActivitiesFlow(uid).collectLatest { activities ->
                val calculatedStreak = calculateStreak(activities)
                val todayDate = getTodayDateString()
                val todayAct = activities.find { it.dateKey == todayDate }

                val firestoreSteps = todayAct?.steps ?: 0
                val currentSensorSteps = stepSensorManager.stepCountState.value
                val currentUiSteps = _uiState.value.todaySteps

                val finalSteps = maxOf(firestoreSteps, currentSensorSteps, currentUiSteps)
                stepSensorManager.syncTodaySteps(uid, finalSteps)

                val pastActivitiesSteps = activities.filter { it.dateKey != todayDate }.sumOf { it.steps }
                val totalAccumulatedSteps = pastActivitiesSteps + finalSteps

                val height = _uiState.value.heightCm.toDoubleOrNull() ?: 175.0
                val weight = _uiState.value.weightKg.toDoubleOrNull() ?: 62.0
                val gender = _uiState.value.gender

                val dist = todayAct?.distanceKm ?: FitnessCalculator.calculateDistanceKm(finalSteps, height, gender)
                val cal = todayAct?.caloriesKcal ?: FitnessCalculator.calculateActiveCalories(finalSteps, weight, height, gender)
                val min = todayAct?.activeMinutes ?: FitnessCalculator.calculateActiveMinutes(finalSteps)

                val xp = FitnessCalculator.calculateUserXp(totalAccumulatedSteps, calculatedStreak)
                val level = FitnessCalculator.calculateUserLevel(xp)

                _uiState.update { currentState ->
                    currentState.copy(
                        allActivities = activities,
                        streakDays = calculatedStreak,
                        todaySteps = finalSteps,
                        todayDistanceKm = dist,
                        todayCaloriesKcal = cal,
                        todayActiveMinutes = min,
                        userXp = xp,
                        userLevel = level
                    )
                }
            }
        }
        userCollectionJobs.add(activityJob)

        val journalJob = viewModelScope.launch {
            journalRepository.getJournalNotesFlow(uid).collectLatest { notes ->
                _uiState.update { currentState ->
                    currentState.copy(journalNotes = notes)
                }
            }
        }
        userCollectionJobs.add(journalJob)
    }

    val currentDeviceLocation: StateFlow<Pair<Double, Double>?> = locationTrackingManager.currentDeviceLocation

    fun fetchInitialLocation() = locationTrackingManager.fetchInitialLocation()
    fun startGpsTracking() = locationTrackingManager.startTracking()
    fun pauseGpsTracking() = locationTrackingManager.pauseTracking()
    fun resumeGpsTracking() = locationTrackingManager.resumeTracking()
    fun stopGpsTracking() = locationTrackingManager.stopTracking()
    fun startGpsSimulation() = locationTrackingManager.startGpsSimulation()

    fun finishAndSaveWorkoutSession() {
        val session = _uiState.value.workoutSession
        if (session.stepsCount > 0 || session.distanceKm > 0) {
            val newSteps = _uiState.value.todaySteps + session.stepsCount
            updateTodaySteps(newSteps)
        }
        _uiState.update { it.copy(lastCompletedSession = session) }
        locationTrackingManager.stopTracking()
    }

    fun seedDemoData() {
        val uid = _uiState.value.uid
        if (uid.isBlank()) return
        val cal = Calendar.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val mockSteps = listOf(8500, 6200, 10400, 7800, 9200, 11500, 6800)

        viewModelScope.launch {
            for (i in 6 downTo 0) {
                val tempCal = cal.clone() as Calendar
                tempCal.add(Calendar.DAY_OF_YEAR, -i)
                val dateStr = sdf.format(tempCal.time)
                val steps = mockSteps[i % mockSteps.size]
                val dist = FitnessCalculator.calculateDistanceKm(steps, 175.0, "Male")
                val kcal = FitnessCalculator.calculateActiveCalories(steps, 62.0)
                val hourly = mapOf("08:00" to steps / 2, "18:00" to steps / 2)

                val act = DailyActivity(
                    dateKey = dateStr,
                    steps = steps,
                    distanceKm = dist,
                    caloriesKcal = kcal,
                    restingKcal = 1550,
                    activeMinutes = steps / 110,
                    hourlySteps = hourly
                )
                activityRepository.saveDailyActivity(uid, act)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stepSensorManager.stopListening()
        locationTrackingManager.stopTracking()
    }

    fun updateTodaySteps(steps: Int) {
        val uid = _uiState.value.uid
        if (uid.isBlank()) return

        val height = _uiState.value.heightCm.toDoubleOrNull() ?: 175.0
        val weight = _uiState.value.weightKg.toDoubleOrNull() ?: 62.0
        val gender = _uiState.value.gender

        val distanceKm = FitnessCalculator.calculateDistanceKm(steps, height, gender)
        val activeCalories = FitnessCalculator.calculateActiveCalories(steps, weight, height, gender)
        val activeMinutes = FitnessCalculator.calculateActiveMinutes(steps)

        val pastActivitiesSteps = _uiState.value.allActivities.filter { it.dateKey != getTodayDateString() }.sumOf { it.steps }
        val totalAccumulatedSteps = pastActivitiesSteps + steps

        val xp = FitnessCalculator.calculateUserXp(totalAccumulatedSteps, _uiState.value.streakDays)
        val level = FitnessCalculator.calculateUserLevel(xp)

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

    fun addSimulatedSteps(additionalSteps: Int = 500) {
        val newSteps = stepSensorManager.addSimulatedSteps(additionalSteps)
        updateTodaySteps(newSteps)
    }

    fun resetSimulatedSteps() {
        val newSteps = stepSensorManager.resetSimulatedSteps()
        updateTodaySteps(newSteps)
    }

    fun updateProfile(fullName: String, email: String) {
        val uid = _uiState.value.uid
        if (uid.isBlank()) return
        viewModelScope.launch {
            userRepository.updateProfile(uid, fullName, email)
        }
    }

    fun updatePhotoUri(photoUri: String, photoBase64: String) {
        val uid = _uiState.value.uid
        if (uid.isBlank()) return
        _uiState.update { it.copy(photoUri = photoUri, photoBase64 = photoBase64) }
        viewModelScope.launch {
            userRepository.updatePhotoUri(uid, photoUri, photoBase64)
        }
    }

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

    fun updateMoveGoal(calorieGoal: Int) {
        val uid = _uiState.value.uid
        _uiState.update { it.copy(dailyCalorieGoal = calorieGoal) }
        if (uid.isNotBlank()) {
            viewModelScope.launch {
                userRepository.updateMoveGoal(uid, calorieGoal)
            }
        }
    }

    fun updateStepGoal(stepGoal: Int) {
        val uid = _uiState.value.uid
        _uiState.update { it.copy(dailyStepGoal = stepGoal) }
        if (uid.isNotBlank()) {
            viewModelScope.launch {
                userRepository.updateStepGoal(stepGoal, uid)
            }
        }
    }

    suspend fun updatePassword(currentPass: String, newPass: String): Result<Unit> {
        return authRepository.updatePassword(currentPass, newPass)
    }

    fun addJournalNote(content: String) {
        val uid = _uiState.value.uid
        if (uid.isBlank()) return
        viewModelScope.launch {
            journalRepository.addJournalNote(uid, content)
        }
    }

    fun updateJournalNote(id: String, content: String) {
        val uid = _uiState.value.uid
        if (uid.isBlank() || id.isBlank()) return
        viewModelScope.launch {
            journalRepository.updateJournalNote(uid, id, content)
        }
    }

    fun deleteJournalNote(id: String) {
        val uid = _uiState.value.uid
        if (uid.isBlank()) return
        viewModelScope.launch {
            journalRepository.deleteJournalNote(uid, id)
        }
    }

    fun updatePostContent(postId: String, newContent: String) {
        viewModelScope.launch {
            communityRepository.updatePostContent(postId, newContent)
        }
    }

    fun deleteCommunityPost(postId: String) {
        viewModelScope.launch {
            communityRepository.deleteCommunityPost(postId)
        }
    }

    fun deleteComment(postId: String, commentId: String) {
        viewModelScope.launch {
            communityRepository.deleteComment(postId, commentId)
        }
    }

    fun toggleLikePost(postId: String, isLiked: Boolean) {
        val uid = _uiState.value.uid.ifBlank { authRepository.currentUid ?: "" }
        if (uid.isBlank()) return
        val likerName = _uiState.value.fullName
        viewModelScope.launch {
            communityRepository.toggleLikePost(postId, uid, isLiked, likerName)
        }
    }

    fun signOut() {
        authRepository.signOut()
        handleUserLoggedOut()
    }

    private fun calculateStreak(activities: List<DailyActivity>): Int {
        if (activities.isEmpty()) return 0
        val activityMap = activities.associateBy { it.dateKey }
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance()

        val todayStr = sdf.format(cal.time)
        val todayAct = activityMap[todayStr]
        val todayHasSteps = (todayAct != null && todayAct.steps > 0)

        cal.add(Calendar.DAY_OF_YEAR, -1)
        val realmYesterdayStr = sdf.format(cal.time)
        val yesterdayAct = activityMap[realmYesterdayStr]
        val yesterdayHasSteps = (yesterdayAct != null && yesterdayAct.steps > 0)

        if (!todayHasSteps && !yesterdayHasSteps) {
            return 0
        }

        cal.time = Date()
        var streak = 0
        for (i in 0..365) {
            val dateStr = sdf.format(cal.time)
            val act = activityMap[dateStr]
            if (act != null && act.steps > 0) {
                streak++
            } else if (i == 0) {
                // Today has no steps yet, but yesterday does
            } else {
                break
            }
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    private fun getTodayDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }
}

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
