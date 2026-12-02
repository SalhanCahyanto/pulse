package com.example.pulse.data.sensor

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

// Kelas Utilitas Kalkulator Kesehatan Real-time untuk menghitung jarak, kalori, dan BMR
object FitnessCalculator {

    // Menghitung panjang langkah (stride length) dalam centimeter berdasarkan tinggi dan gender
    fun calculateStrideLengthCm(heightCm: Double, gender: String): Double {
        val safeHeight = if (heightCm <= 0) 175.0 else heightCm
        val multiplier = if (gender.equals("Female", ignoreCase = true)) 0.413 else 0.415
        return safeHeight * multiplier
    }

    // Menghitung Jarak Tempuh (km) secara realistis dari jumlah langkah (dibulatkan 2 desimal)
    fun calculateDistanceKm(steps: Int, heightCm: Double, gender: String): Double {
        if (steps <= 0 || heightCm <= 0) return 0.0
        val strideCm = calculateStrideLengthCm(heightCm, gender)
        val distanceKm = (steps * strideCm) / 100000.0
        return Math.round(distanceKm * 100.0) / 100.0
    }

    // Menghitung Kalori Aktif Terbakar (Active Kcal) berdasarkan jarak tempuh & berat badan
    fun calculateActiveCalories(steps: Int, weightKg: Double, heightCm: Double = 175.0, gender: String = "Male"): Int {
        if (steps <= 0 || weightKg <= 0) return 0
        val distanceKm = calculateDistanceKm(steps, heightCm, gender)
        return (distanceKm * weightKg * 0.75).roundToInt().coerceAtLeast(0)
    }

    // Menghitung BMR / Resting Calories menggunakan rumus Mifflin-St Jeor (aman dari input <= 0)
    fun calculateRestingCalories(weightKg: Double, heightCm: Double, age: Int, gender: String): Int {
        val safeWeight = if (weightKg <= 0) 62.0 else weightKg
        val safeHeight = if (heightCm <= 0) 175.0 else heightCm
        val safeAge = if (age <= 0) 28 else age
        val isFemale = gender.equals("Female", ignoreCase = true)

        val bmr = (10 * safeWeight) + (6.25 * safeHeight) - (5 * safeAge) + if (isFemale) -161 else 5
        return bmr.toInt().coerceAtLeast(1200)
    }

    // Menghitung estimasi menit aktif dari jumlah langkah (110 langkah/menit)
    fun calculateActiveMinutes(steps: Int): Int {
        if (steps <= 0) return 0
        return (steps / 110).coerceAtLeast(0)
    }

    // Menghitung usia dari string tanggal lahir
    fun calculateAge(birthDateString: String): Int {
        return try {
            val date = if (birthDateString.contains("/")) {
                val parts = birthDateString.split("/").map { it.trim() }
                if (parts.size == 3) {
                    val day = parts[0].padStart(2, '0')
                    val month = parts[1].padStart(2, '0')
                    val year = parts[2]
                    SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).parse("$day/$month/$year")
                } else null
            } else {
                SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).parse(birthDateString)
            }

            if (date != null) {
                val dob = Calendar.getInstance().apply { time = date }
                val today = Calendar.getInstance()
                var age = today.get(Calendar.YEAR) - dob.get(Calendar.YEAR)
                if (today.get(Calendar.DAY_OF_YEAR) < dob.get(Calendar.DAY_OF_YEAR)) {
                    age--
                }
                age.coerceIn(10, 100)
            } else 28
        } catch (_: Exception) {
            28
        }
    }

    // Menghitung Indeks Massa Tubuh (BMI)
    fun calculateBmi(heightCm: Double, weightKg: Double): Double {
        if (heightCm <= 0 || weightKg <= 0) return 22.0
        val heightM = heightCm / 100.0
        val bmi = weightKg / (heightM * heightM)
        return Math.round(bmi * 10.0) / 10.0
    }

    // Mendapatkan Kategori BMI
    fun getBmiCategory(bmi: Double): String {
        return when {
            bmi < 18.5 -> "Underweight (Kurus)"
            bmi in 18.5..24.9 -> "Normal (Ideal)"
            bmi in 25.0..29.9 -> "Overweight (Gemuk)"
            else -> "Obese (Obesitas)"
        }
    }

    // Mendapatkan Rekomendasi Target Langkah & Kalori Personal
    fun getPersonalizedRecommendation(bmi: Double): Pair<Int, Int> {
        return when {
            bmi < 18.5 -> 8000 to 400
            bmi in 18.5..24.9 -> 10000 to 450
            bmi in 25.0..29.9 -> 12000 to 550
            else -> 14000 to 650
        }
    }

    // Menghitung Total XP berdasarkan akumulasi langkah & streak (Dimulai dari 0 untuk akun baru)
    fun calculateUserXp(steps: Int, streakDays: Int): Int {
        val stepXp = steps / 10
        val streakXp = streakDays * 150
        return (stepXp + streakXp).coerceAtLeast(0)
    }

    // Menghitung Level Pengguna dari Total XP (Mulai dari Level 1)
    fun calculateUserLevel(totalXp: Int): Int {
        return (1 + (totalXp / 1000)).coerceAtLeast(1)
    }
}
