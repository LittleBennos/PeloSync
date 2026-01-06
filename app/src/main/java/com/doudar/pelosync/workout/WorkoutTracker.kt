package com.doudar.pelosync.workout

import com.doudar.pelosync.data.BikeMetrics
import com.doudar.pelosync.data.UserProfile
import com.doudar.pelosync.data.Workout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks workout state and accumulates statistics.
 * Auto-detects workout start/end based on cadence.
 */
class WorkoutTracker(private var userProfile: UserProfile) {

    companion object {
        // Start workout when cadence > threshold for this many consecutive readings
        private const val START_CADENCE_THRESHOLD = 30
        private const val START_CONSECUTIVE_READINGS = 10 // ~1 second at 10Hz

        // End workout when cadence = 0 for this duration
        private const val END_ZERO_CADENCE_MS = 60_000L // 60 seconds
    }

    private var calorieCalculator = CalorieCalculator(userProfile)

    // Workout state
    private val _isActive = MutableStateFlow(false)
    val isActive: StateFlow<Boolean> = _isActive.asStateFlow()

    private val _currentStats = MutableStateFlow(WorkoutStats())
    val currentStats: StateFlow<WorkoutStats> = _currentStats.asStateFlow()

    // Internal tracking
    private var startTime: Long = 0
    private var lastUpdateTime: Long = 0
    private var consecutiveActiveReadings = 0
    private var lastZeroCadenceTime: Long = 0

    // Accumulators
    private var totalCalories = 0f
    private var totalPower = 0L
    private var totalCadence = 0L
    private var totalResistance = 0L
    private var maxPower = 0
    private var readingCount = 0
    private var totalDistanceKm = 0f

    fun updateProfile(profile: UserProfile) {
        userProfile = profile
        calorieCalculator = CalorieCalculator(profile)
    }

    /**
     * Process new bike metrics. Call this at regular intervals (e.g., 10Hz).
     */
    fun onMetrics(metrics: BikeMetrics) {
        val now = System.currentTimeMillis()

        if (!_isActive.value) {
            // Check for workout start
            if (metrics.cadence >= START_CADENCE_THRESHOLD) {
                consecutiveActiveReadings++
                if (consecutiveActiveReadings >= START_CONSECUTIVE_READINGS) {
                    startWorkout(now)
                }
            } else {
                consecutiveActiveReadings = 0
            }
        } else {
            // Workout is active - accumulate stats
            val deltaSeconds = if (lastUpdateTime > 0) {
                (now - lastUpdateTime) / 1000f
            } else {
                0.1f // Assume 100ms if first reading
            }

            // Accumulate calories
            val deltaCalories = calorieCalculator.calculateCalories(metrics.power, deltaSeconds)
            totalCalories += deltaCalories

            // Accumulate distance (speed in km/h, delta in seconds)
            val deltaDistanceKm = (metrics.speed * deltaSeconds) / 3600f
            totalDistanceKm += deltaDistanceKm

            // Track stats
            totalPower += metrics.power
            totalCadence += metrics.cadence
            totalResistance += metrics.resistance
            if (metrics.power > maxPower) maxPower = metrics.power
            readingCount++

            // Check for workout end
            if (metrics.cadence == 0) {
                if (lastZeroCadenceTime == 0L) {
                    lastZeroCadenceTime = now
                } else if (now - lastZeroCadenceTime >= END_ZERO_CADENCE_MS) {
                    endWorkout(now)
                }
            } else {
                lastZeroCadenceTime = 0
            }

            // Update current stats
            updateStats(now)
        }

        lastUpdateTime = now
    }

    private fun startWorkout(time: Long) {
        _isActive.value = true
        startTime = time
        lastUpdateTime = time
        lastZeroCadenceTime = 0

        // Reset accumulators
        totalCalories = 0f
        totalPower = 0
        totalCadence = 0
        totalResistance = 0
        maxPower = 0
        readingCount = 0
        totalDistanceKm = 0f

        updateStats(time)
    }

    private fun endWorkout(time: Long) {
        _isActive.value = false
        consecutiveActiveReadings = 0
        updateStats(time)
    }

    private fun updateStats(now: Long) {
        val durationSeconds = if (startTime > 0) ((now - startTime) / 1000).toInt() else 0

        _currentStats.value = WorkoutStats(
            durationSeconds = durationSeconds,
            calories = totalCalories,
            avgPower = if (readingCount > 0) (totalPower / readingCount).toInt() else 0,
            maxPower = maxPower,
            avgCadence = if (readingCount > 0) (totalCadence / readingCount).toInt() else 0,
            avgResistance = if (readingCount > 0) (totalResistance / readingCount).toInt() else 0,
            distanceKm = totalDistanceKm
        )
    }

    /**
     * Force start a workout (manual override).
     */
    fun forceStart() {
        if (!_isActive.value) {
            startWorkout(System.currentTimeMillis())
        }
    }

    /**
     * Force end a workout (manual override).
     * @return Completed workout data, or null if no workout was active
     */
    fun forceEnd(): Workout? {
        if (!_isActive.value) return null

        val now = System.currentTimeMillis()
        endWorkout(now)

        return createWorkout(now)
    }

    /**
     * Get the completed workout when workout ends naturally.
     */
    fun getCompletedWorkout(): Workout? {
        if (_isActive.value) return null
        if (startTime == 0L) return null

        return createWorkout(lastUpdateTime)
    }

    private fun createWorkout(endTime: Long): Workout {
        val stats = _currentStats.value
        return Workout(
            startTime = startTime,
            endTime = endTime,
            durationSeconds = stats.durationSeconds,
            calories = stats.calories,
            avgPower = stats.avgPower,
            maxPower = stats.maxPower,
            avgCadence = stats.avgCadence,
            avgResistance = stats.avgResistance,
            distanceKm = stats.distanceKm
        )
    }

    /**
     * Reset tracker state without saving workout.
     */
    fun reset() {
        _isActive.value = false
        startTime = 0
        lastUpdateTime = 0
        consecutiveActiveReadings = 0
        lastZeroCadenceTime = 0
        totalCalories = 0f
        totalPower = 0
        totalCadence = 0
        totalResistance = 0
        maxPower = 0
        readingCount = 0
        totalDistanceKm = 0f
        _currentStats.value = WorkoutStats()
    }
}

data class WorkoutStats(
    val durationSeconds: Int = 0,
    val calories: Float = 0f,
    val avgPower: Int = 0,
    val maxPower: Int = 0,
    val avgCadence: Int = 0,
    val avgResistance: Int = 0,
    val distanceKm: Float = 0f
) {
    val durationFormatted: String
        get() {
            val hours = durationSeconds / 3600
            val minutes = (durationSeconds % 3600) / 60
            val seconds = durationSeconds % 60
            return if (hours > 0) {
                String.format("%d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format("%d:%02d", minutes, seconds)
            }
        }
}
