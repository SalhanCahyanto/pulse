package com.example.pulse

import com.example.pulse.data.sensor.FitnessCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FitnessCalculatorTest {

    @Test
    fun calculateStrideLengthCm_maleAndFemale_returnsCorrectValues() {
        val maleStride = FitnessCalculator.calculateStrideLengthCm(175.0, "Male")
        val femaleStride = FitnessCalculator.calculateStrideLengthCm(160.0, "Female")

        assertEquals(72.625, maleStride, 0.001)
        assertEquals(66.08, femaleStride, 0.001)
    }

    @Test
    fun calculateDistanceKm_zeroStepsAndTenThousandSteps_returnsCorrectDistance() {
        val zeroDistance = FitnessCalculator.calculateDistanceKm(0, 175.0, "Male")
        val TenKDistance = FitnessCalculator.calculateDistanceKm(10000, 175.0, "Male")

        assertEquals(0.0, zeroDistance, 0.001)
        assertEquals(7.26, TenKDistance, 0.01)
    }

    @Test
    fun calculateActiveCalories_validInputs_returnsExpectedCalories() {
        val calories = FitnessCalculator.calculateActiveCalories(10000, 62.0, 175.0, "Male")
        assertTrue(calories > 0)
    }

    @Test
    fun calculateRestingCalories_mifflinStJeorFormula_maleAndFemale() {
        val maleBmr = FitnessCalculator.calculateRestingCalories(62.0, 175.0, 28, "Male")
        val femaleBmr = FitnessCalculator.calculateRestingCalories(55.0, 160.0, 25, "Female")

        assertTrue(maleBmr >= 1200)
        assertTrue(femaleBmr >= 1200)
    }

    @Test
    fun calculateBmiAndCategories_correctClassifications() {
        val underweightBmi = FitnessCalculator.calculateBmi(175.0, 50.0)
        val normalBmi = FitnessCalculator.calculateBmi(175.0, 62.0)
        val overweightBmi = FitnessCalculator.calculateBmi(175.0, 80.0)
        val obeseBmi = FitnessCalculator.calculateBmi(175.0, 100.0)

        assertEquals("Underweight (Kurus)", FitnessCalculator.getBmiCategory(underweightBmi))
        assertEquals("Normal (Ideal)", FitnessCalculator.getBmiCategory(normalBmi))
        assertEquals("Overweight (Gemuk)", FitnessCalculator.getBmiCategory(overweightBmi))
        assertEquals("Obese (Obesitas)", FitnessCalculator.getBmiCategory(obeseBmi))
    }

    @Test
    fun getPersonalizedRecommendation_returnsStepAndCaloriePairs() {
        val (stepsNormal, caloriesNormal) = FitnessCalculator.getPersonalizedRecommendation(20.2)
        assertEquals(10000, stepsNormal)
        assertEquals(450, caloriesNormal)
    }

    @Test
    fun calculateUserXpAndLevel_returnsCorrectLevelProgression() {
        val xp = FitnessCalculator.calculateUserXp(10000, 7)
        val level = FitnessCalculator.calculateUserLevel(xp)

        assertTrue(xp >= 11000)
        assertTrue(level >= 12)
    }

    @Test
    fun edgeCases_invalidHeightsWeightsAndZeroSteps_returnsSafeDefaults() {
        val zeroStepsDist = FitnessCalculator.calculateDistanceKm(0, 0.0, "Male")
        val zeroWeightCal = FitnessCalculator.calculateActiveCalories(0, 0.0, 0.0, "Male")
        val safeBmr = FitnessCalculator.calculateRestingCalories(0.0, 0.0, 0, "Male")
        val safeBmi = FitnessCalculator.calculateBmi(0.0, 0.0)
        val age = FitnessCalculator.calculateAge("invalid-date-format")

        assertEquals(0.0, zeroStepsDist, 0.001)
        assertEquals(0, zeroWeightCal)
        assertTrue(safeBmr >= 1200)
        assertEquals(22.0, safeBmi, 0.001)
        assertEquals(28, age)
    }
}
