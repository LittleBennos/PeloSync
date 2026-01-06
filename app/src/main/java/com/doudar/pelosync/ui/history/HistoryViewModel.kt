package com.doudar.pelosync.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.doudar.pelosync.data.AppDatabase
import com.doudar.pelosync.data.Workout
import com.doudar.pelosync.workout.WorkoutRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WorkoutRepository(AppDatabase.getInstance(application))

    val workouts: StateFlow<List<Workout>> = repository.getAllWorkouts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalCalories: StateFlow<Float> = repository.getTotalCalories()
        .map { it ?: 0f }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0f)

    val workoutCount: StateFlow<Int> = repository.getWorkoutCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
}
