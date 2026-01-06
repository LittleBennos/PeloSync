package com.doudar.pelosync.workout

import com.doudar.pelosync.data.AppDatabase
import com.doudar.pelosync.data.Workout
import kotlinx.coroutines.flow.Flow

class WorkoutRepository(private val database: AppDatabase) {

    private val dao = database.workoutDao()

    fun getAllWorkouts(): Flow<List<Workout>> = dao.getAllWorkouts()

    fun getRecentWorkouts(limit: Int = 10): Flow<List<Workout>> = dao.getRecentWorkouts(limit)

    suspend fun getWorkoutById(id: Long): Workout? = dao.getWorkoutById(id)

    fun getTotalCalories(): Flow<Float?> = dao.getTotalCalories()

    fun getWorkoutCount(): Flow<Int> = dao.getWorkoutCount()

    suspend fun saveWorkout(workout: Workout): Long = dao.insert(workout)

    suspend fun deleteWorkout(workout: Workout) = dao.delete(workout)

    suspend fun deleteAllWorkouts() = dao.deleteAll()
}
