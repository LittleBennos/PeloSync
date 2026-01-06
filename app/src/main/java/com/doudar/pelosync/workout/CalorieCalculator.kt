package com.doudar.pelosync.workout

import com.doudar.pelosync.data.Gender
import com.doudar.pelosync.data.UserProfile

/**
 * Calculates calories burned during cycling based on power output and user profile.
 */
class CalorieCalculator(private val profile: UserProfile) {

    companion object {
        // Conversion: 1 kJ = 0.239 kcal
        private const val KJ_TO_KCAL = 0.239f

        // Joules per watt-second
        private const val JOULES_PER_WATT_SECOND = 1f
    }

    /**
     * Calculate calories burned for a given power output over a time interval.
     *
     * Formula: Calories = (Power × Time × 3.6) / (Efficiency × 1000)
     *
     * Where:
     * - Power is in watts
     * - Time is in seconds
     * - Efficiency is mechanical efficiency (0.20-0.25)
     * - Result is in kcal
     *
     * @param powerWatts Current power output in watts
     * @param durationSeconds Duration in seconds
     * @return Calories burned (kcal)
     */
    fun calculateCalories(powerWatts: Int, durationSeconds: Float): Float {
        if (powerWatts <= 0 || durationSeconds <= 0) return 0f

        // Work done in kilojoules
        val workKj = (powerWatts * durationSeconds) / 1000f

        // Total energy expenditure accounting for efficiency
        // Lower efficiency = more calories burned for same work output
        val totalEnergyKj = workKj / profile.efficiencyFactor

        // Convert to kcal
        return totalEnergyKj * KJ_TO_KCAL
    }

    /**
     * Calculate calories per hour at a given power output.
     * Useful for displaying estimated calorie burn rate.
     *
     * @param powerWatts Current power output in watts
     * @return Calories per hour (kcal/hr)
     */
    fun caloriesPerHour(powerWatts: Int): Float {
        return calculateCalories(powerWatts, 3600f)
    }

    /**
     * Alternative calculation using heart rate (more accurate if HR available).
     * Uses gender-specific formulas.
     *
     * Male: Cal/min = (-55.0969 + 0.6309×HR + 0.1988×Weight + 0.2017×Age) / 4.184
     * Female: Cal/min = (-20.4022 + 0.4472×HR - 0.1263×Weight + 0.074×Age) / 4.184
     *
     * @param heartRate Current heart rate in BPM
     * @param durationMinutes Duration in minutes
     * @return Calories burned (kcal)
     */
    fun calculateCaloriesWithHeartRate(heartRate: Int, durationMinutes: Float): Float {
        if (heartRate <= 0 || durationMinutes <= 0) return 0f

        val calPerMin = when (profile.gender) {
            Gender.MALE -> {
                (-55.0969 + (0.6309 * heartRate) + (0.1988 * profile.weightKg) + (0.2017 * profile.age)) / 4.184
            }
            Gender.FEMALE -> {
                (-20.4022 + (0.4472 * heartRate) - (0.1263 * profile.weightKg) + (0.074 * profile.age)) / 4.184
            }
            Gender.OTHER -> {
                // Average of male and female formulas
                val male = (-55.0969 + (0.6309 * heartRate) + (0.1988 * profile.weightKg) + (0.2017 * profile.age)) / 4.184
                val female = (-20.4022 + (0.4472 * heartRate) - (0.1263 * profile.weightKg) + (0.074 * profile.age)) / 4.184
                (male + female) / 2
            }
        }

        return (calPerMin * durationMinutes).toFloat().coerceAtLeast(0f)
    }
}
