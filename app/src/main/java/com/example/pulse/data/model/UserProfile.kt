package com.example.pulse.data.model

data class UserProfile(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val photoUri: String = "",
    val photoBase64: String = "",
    val birthDate: String = "",
    val gender: String = "Male",
    val heightCm: Int = 175,
    val weightKg: Double = 62.0,
    val dailyStepGoal: Int = 10000,
    val dailyCalorieGoal: Int = 450,
    val currentStreak: Int = 0,
    val level: Int = 1,
    val xp: Int = 0
)
