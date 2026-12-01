package com.example.pulse.util

import com.example.pulse.data.model.DailyActivity
import com.example.pulse.data.sensor.FitnessCalculator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class StatChartItem(
    val label: String,
    val steps: Int,
    val distanceKm: Double,
    val caloriesKcal: Int,
    val isHighlighted: Boolean = false
)

data class StatSummary(
    val avgSteps: Int,
    val highestSteps: Int,
    val lowestSteps: Int,
    val avgDistanceKm: Double,
    val highestDistanceKm: Double,
    val lowestDistanceKm: Double,
    val avgCaloriesKcal: Int,
    val highestCaloriesKcal: Int,
    val lowestCaloriesKcal: Int
)

object StatsAggregator {

    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    fun getDayData(todayAct: DailyActivity?): List<StatChartItem> {
        val slots = listOf("00:00", "02:00", "04:00", "06:00", "08:00", "10:00", "12:00", "14:00", "16:00", "18:00", "20:00", "22:00")
        val hourlyMap = todayAct?.hourlySteps ?: emptyMap()
        val currentHour = SimpleDateFormat("HH:00", Locale.getDefault()).format(Date())

        return slots.map { slot ->
            val hourInt = slot.substringBefore(":").toInt()
            val h1 = String.format("%02d:00", hourInt)
            val h2 = String.format("%02d:00", hourInt + 1)
            val stepsSlot = (hourlyMap[h1] ?: 0) + (hourlyMap[h2] ?: 0)
            val dist = FitnessCalculator.calculateDistanceKm(stepsSlot, 175.0, "Male")
            val cal = FitnessCalculator.calculateActiveCalories(stepsSlot, 62.0)
            StatChartItem(slot, stepsSlot, dist, cal, isHighlighted = (slot == currentHour || h2 == currentHour))
        }
    }

    fun getWeekData(activities: List<DailyActivity>): List<StatChartItem> {
        val actMap = activities.associateBy { it.dateKey }
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)

        val labels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val todayStr = sdf.format(Date())

        return labels.map { label ->
            val dateStr = sdf.format(cal.time)
            val act = actMap[dateStr]
            val steps = act?.steps ?: 0
            val dist = act?.distanceKm ?: FitnessCalculator.calculateDistanceKm(steps, 175.0, "Male")
            val kcal = act?.caloriesKcal ?: FitnessCalculator.calculateActiveCalories(steps, 62.0)
            val isToday = dateStr == todayStr

            cal.add(Calendar.DAY_OF_YEAR, 1)
            StatChartItem(label, steps, dist, kcal, isHighlighted = isToday)
        }
    }

    fun getMonthData(activities: List<DailyActivity>): List<StatChartItem> {
        val actMap = activities.associateBy { it.dateKey }
        val cal = Calendar.getInstance()
        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val yearMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        val todayStr = sdf.format(Date())

        return (1..maxDays).map { day ->
            val dateStr = String.format("%s-%02d", yearMonth, day)
            val act = actMap[dateStr]
            val steps = act?.steps ?: 0
            val dist = act?.distanceKm ?: FitnessCalculator.calculateDistanceKm(steps, 175.0, "Male")
            val kcal = act?.caloriesKcal ?: FitnessCalculator.calculateActiveCalories(steps, 62.0)
            val isToday = dateStr == todayStr

            StatChartItem("$day", steps, dist, kcal, isHighlighted = isToday)
        }
    }

    fun getYearData(activities: List<DailyActivity>): List<StatChartItem> {
        val currentYear = SimpleDateFormat("yyyy", Locale.getDefault()).format(Date())
        val monthLabels = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val currentMonthIdx = Calendar.getInstance().get(Calendar.MONTH)

        val yearActs = activities.filter { it.dateKey.startsWith(currentYear) }
        val monthMap = (1..12).associateWith { m ->
            val mStr = String.format("%s-%02d", currentYear, m)
            yearActs.filter { it.dateKey.startsWith(mStr) }
        }

        return monthLabels.mapIndexed { idx, label ->
            val list = monthMap[idx + 1] ?: emptyList()
            val totalSteps = list.sumOf { it.steps }
            val avgSteps = if (list.isNotEmpty()) totalSteps / list.size else 0
            val dist = FitnessCalculator.calculateDistanceKm(avgSteps, 175.0, "Male")
            val kcal = FitnessCalculator.calculateActiveCalories(avgSteps, 62.0)

            StatChartItem(label, avgSteps, dist, kcal, isHighlighted = (idx == currentMonthIdx))
        }
    }

    fun getWeeklyActiveDays(activities: List<DailyActivity>): List<Boolean> {
        val actMap = activities.associateBy { it.dateKey }
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)

        return (0..6).map {
            val dateStr = sdf.format(cal.time)
            val act = actMap[dateStr]
            val isActive = (act != null && act.steps > 0)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            isActive
        }
    }

    fun calculateSummary(items: List<StatChartItem>): StatSummary {
        val nonZeroItems = items.filter { it.steps > 0 }
        val count = if (nonZeroItems.isNotEmpty()) nonZeroItems.size else 1

        val avgSteps = if (nonZeroItems.isNotEmpty()) (nonZeroItems.sumOf { it.steps } / count) else 0
        val maxSteps = items.maxOfOrNull { it.steps } ?: 0
        val minSteps = if (nonZeroItems.isNotEmpty()) nonZeroItems.minOf { it.steps } else 0

        val avgDist = if (nonZeroItems.isNotEmpty()) (nonZeroItems.sumOf { it.distanceKm } / count) else 0.0
        val maxDist = items.maxOfOrNull { it.distanceKm } ?: 0.0
        val minDist = if (nonZeroItems.isNotEmpty()) nonZeroItems.minOf { it.distanceKm } else 0.0

        val avgCal = if (nonZeroItems.isNotEmpty()) (nonZeroItems.sumOf { it.caloriesKcal } / count) else 0
        val maxCal = items.maxOfOrNull { it.caloriesKcal } ?: 0
        val minCal = if (nonZeroItems.isNotEmpty()) nonZeroItems.minOf { it.caloriesKcal } else 0

        return StatSummary(
            avgSteps = avgSteps,
            highestSteps = maxSteps,
            lowestSteps = minSteps,
            avgDistanceKm = Math.round(avgDist * 100.0) / 100.0,
            highestDistanceKm = Math.round(maxDist * 100.0) / 100.0,
            lowestDistanceKm = Math.round(minDist * 100.0) / 100.0,
            avgCaloriesKcal = avgCal,
            highestCaloriesKcal = maxCal,
            lowestCaloriesKcal = minCal
        )
    }
}
