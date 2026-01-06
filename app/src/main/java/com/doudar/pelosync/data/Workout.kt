package com.doudar.pelosync.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workouts")
data class Workout(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val startTime: Long,
    val endTime: Long,
    val durationSeconds: Int,
    val calories: Float,
    val avgPower: Int,
    val maxPower: Int,
    val avgCadence: Int,
    val avgResistance: Int,
    val distanceKm: Float
)
