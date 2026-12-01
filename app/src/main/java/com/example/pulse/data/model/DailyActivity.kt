package com.example.pulse.data.model

data class DailyActivity(
    val dateKey: String = "",
    val steps: Int = 0,
    val distanceKm: Double = 0.0,
    val caloriesKcal: Int = 0,
    val restingKcal: Int = 0,
    val activeMinutes: Int = 0,
    val hourlySteps: Map<String, Int> = emptyMap()
)
