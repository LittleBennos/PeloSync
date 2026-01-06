package com.doudar.pelosync.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.doudar.pelosync.MainActivity
import com.doudar.pelosync.R
import com.doudar.pelosync.data.BikeMetrics
import com.doudar.pelosync.workout.WorkoutStats

class ServiceNotification(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "pelosync_service"
        const val NOTIFICATION_ID = 1
    }

    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "PeloSync Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows live bike metrics"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun createNotification(
        metrics: BikeMetrics,
        workoutStats: WorkoutStats?,
        isWorkoutActive: Boolean,
        isMqttConnected: Boolean
    ): Notification {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isWorkoutActive) {
            "Workout Active - ${workoutStats?.durationFormatted ?: "0:00"}"
        } else {
            "PeloSync Running"
        }

        val content = buildString {
            append("${metrics.power}W | ${metrics.cadence}RPM | ${metrics.resistance}%")
            if (isWorkoutActive && workoutStats != null) {
                append(" | ${String.format("%.0f", workoutStats.calories)} kcal")
            }
        }

        val subText = if (isMqttConnected) "MQTT Connected" else "MQTT Disconnected"

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(content)
            .setSubText(subText)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    fun updateNotification(
        metrics: BikeMetrics,
        workoutStats: WorkoutStats?,
        isWorkoutActive: Boolean,
        isMqttConnected: Boolean
    ) {
        val notification = createNotification(metrics, workoutStats, isWorkoutActive, isMqttConnected)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}
