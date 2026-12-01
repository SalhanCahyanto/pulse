package com.example.pulse.data.sensor

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// Kelas Utilitas Kalkulator Kesehatan Real-time untuk menghitung jarak, kalori, dan BMR
object FitnessCalculator {

    // Menghitung panjang langkah (stride length) dalam centimeter berdasarkan tinggi dan gender
    fun calculateStrideLengthCm(heightCm: Double, gender: String): Double {
        val multiplier = if (gender.equals("Female", ignoreCase = true)) 0.413 else 0.415
        return heightCm * multiplier
    }

    // Menghitung Jarak Tempuh (km) secara realistis dari jumlah langkah
    fun calculateDistanceKm(steps: Int, heightCm: Double, gender: String): Double {
        val strideCm = calculateStrideLengthCm(heightCm, gender)
        val distanceKm = (steps * strideCm) / 100000.0
        return (Math.round(distanceKm * 100.0) / 100.0)
    }

    // Menghitung Kalori Aktif Terbakar (Active Kcal) berdasarkan berat badan dan langkah
    fun calculateActiveCalories(steps: Int, weightKg: Double): Int {
        val weightFactor = weightKg / 70.0
        val calories = steps * 0.04 * weightFactor
        return calories.toInt()
    }

    // Menghitung BMR / Resting Calories menggunakan rumus Mifflin-St Jeor
    fun calculateRestingCalories(weightKg: Double, heightCm: Double, age: Int, gender: String): Int {
        val isFemale = gender.equals("Female", ignoreCase = true)
        val bmr = (10 * weightKg) + (6.25 * heightCm) - (5 * age) + if (isFemale) -161 else 5
        return bmr.toInt().coerceAtLeast(1200)
    }

    // Menghitung estimasi menit aktif dari jumlah langkah
    fun calculateActiveMinutes(steps: Int): Int {
        return (steps / 130).coerceAtLeast(0)
    }

    // Menghitung usia dari string tanggal lahir (Format: "18 May 1996" atau "15 / 08 / 1995")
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
        } catch (e: Exception) {
            28 // Default usia jika parsing gagal
        }
    }

    // Menghitung Indeks Massa Tubuh (BMI)
    fun calculateBmi(heightCm: Double, weightKg: Double): Double {
        val heightM = heightCm / 100.0
        if (heightM <= 0) return 22.0
        val bmi = weightKg / (heightM * heightM)
        return (Math.round(bmi * 10.0) / 10.0)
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

    // Menghitung Total XP berdasarkan langkah & aktivitas
    fun calculateUserXp(steps: Int, streakDays: Int): Int {
        val stepXp = steps / 10
        val streakXp = streakDays * 150
        return (11000 + stepXp + streakXp)
    }

    // Menghitung Level Pengguna dari Total XP
    fun calculateUserLevel(totalXp: Int): Int {
        return (1 + (totalXp / 1000)).coerceAtLeast(1)
    }
}
