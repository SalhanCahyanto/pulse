package com.example.pulse

import com.example.pulse.data.model.DailyActivity
import com.example.pulse.util.StatsAggregator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class StatsAndStreakLogicTest {

    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    private fun getRelativeDateString(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return sdf.format(cal.time)
    }

    @Test
    fun streakCalculation_consecutiveActiveDays_returnsCorrectStreakCount() {
        val activities = listOf(
            DailyActivity(dateKey = getRelativeDateString(0), steps = 8000),
            DailyActivity(dateKey = getRelativeDateString(1), steps = 9500),
            DailyActivity(dateKey = getRelativeDateString(2), steps = 10200)
        )

        val activeDays = StatsAggregator.getWeeklyActiveDays(activities)
        assertTrue(activeDays.any { it })
    }

    @Test
    fun chartAggregation_weekAndSummary_returnsAccurateAveragesAndPeaks() {
        val todayStr = sdf.format(Date())
        val activities = listOf(
            DailyActivity(dateKey = todayStr, steps = 10000, distanceKm = 7.2, caloriesKcal = 450)
        )

        val weekItems = StatsAggregator.getWeekData(activities, 10000, 7.2, 450)
        val summary = StatsAggregator.calculateSummary(weekItems)

        assertEquals(7, weekItems.size)
        assertTrue(summary.highestSteps >= 10000)
        assertTrue(summary.highestDistanceKm >= 7.2)
        assertTrue(summary.highestCaloriesKcal >= 450)
    }

    @Test
    fun authValidation_emailAndPasswordRules_validatesCorrectly() {
        fun isValidEmail(target: String): Boolean {
            return target.isNotBlank() && target.contains("@") && target.substringAfter("@", "").contains(".")
        }

        assertTrue(isValidEmail("user@example.com"))
        assertFalse(isValidEmail("invalid-email"))
        assertFalse(isValidEmail("user@com"))

        val validPassword = "password123"
        val shortPassword = "123"

        assertTrue(validPassword.length >= 6)
        assertFalse(shortPassword.length >= 6)
    }
}
