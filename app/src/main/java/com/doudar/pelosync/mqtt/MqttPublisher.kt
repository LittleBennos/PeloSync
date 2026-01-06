package com.doudar.pelosync.mqtt

import com.doudar.pelosync.data.BikeMetrics
import com.doudar.pelosync.data.Workout
import com.doudar.pelosync.workout.WorkoutStats
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class MqttPublisher(
    private val clientManager: MqttClientManager,
    private var settings: MqttSettings
) {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    fun updateSettings(newSettings: MqttSettings) {
        settings = newSettings
    }

    fun publishMetrics(metrics: BikeMetrics) {
        if (!clientManager.isConnected) return

        // Individual metrics
        clientManager.publish(settings.topicFor("power"), metrics.power.toString())
        clientManager.publish(settings.topicFor("cadence"), metrics.cadence.toString())
        clientManager.publish(settings.topicFor("resistance"), metrics.resistance.toString())
        clientManager.publish(settings.topicFor("speed"), String.format("%.1f", metrics.speed))

        // Combined state as JSON
        val state = JSONObject().apply {
            put("power", metrics.power)
            put("cadence", metrics.cadence)
            put("resistance", metrics.resistance)
            put("speed", metrics.speed)
            put("timestamp", dateFormat.format(Date(metrics.timestamp)))
        }
        clientManager.publish(settings.topicFor("state"), state.toString())
    }

    fun publishWorkoutState(
        isActive: Boolean,
        stats: WorkoutStats,
        totalLifetimeCalories: Float
    ) {
        if (!clientManager.isConnected) return

        clientManager.publish(settings.topicFor("workout_active"), isActive.toString())
        clientManager.publish(settings.topicFor("workout_duration"), stats.durationSeconds.toString())
        clientManager.publish(settings.topicFor("calories"), String.format("%.1f", stats.calories))
        clientManager.publish(settings.topicFor("calories_total"), String.format("%.1f", totalLifetimeCalories))
    }

    fun publishWorkoutSummary(workout: Workout) {
        if (!clientManager.isConnected) return

        val summary = JSONObject().apply {
            put("start_time", dateFormat.format(Date(workout.startTime)))
            put("end_time", dateFormat.format(Date(workout.endTime)))
            put("duration_seconds", workout.durationSeconds)
            put("calories_burned", workout.calories)
            put("avg_power", workout.avgPower)
            put("max_power", workout.maxPower)
            put("avg_cadence", workout.avgCadence)
            put("avg_resistance", workout.avgResistance)
            put("distance_km", workout.distanceKm)
        }

        clientManager.publishRetained(settings.topicFor("workout_summary"), summary.toString())
    }

    fun publishDiagnostics(
        firmwareVersion: String?,
        serialNumber: String?,
        calibrationState: Int
    ) {
        if (!clientManager.isConnected) return

        firmwareVersion?.let {
            clientManager.publishRetained(settings.topicFor("diagnostics/firmware"), it)
        }
        serialNumber?.let {
            clientManager.publishRetained(settings.topicFor("diagnostics/serial"), it)
        }
        clientManager.publishRetained(
            settings.topicFor("diagnostics/calibration"),
            calibrationState.toString()
        )
    }
}
