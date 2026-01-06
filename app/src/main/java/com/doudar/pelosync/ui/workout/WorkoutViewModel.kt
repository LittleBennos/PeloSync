package com.doudar.pelosync.ui.workout

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.doudar.pelosync.data.*
import com.doudar.pelosync.sensor.BikeDataReader
import com.doudar.pelosync.workout.WorkoutRepository
import com.doudar.pelosync.workout.WorkoutStats
import com.doudar.pelosync.workout.WorkoutTracker
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class WorkoutViewModel(application: Application) : AndroidViewModel(application) {

    private val bikeDataReader = BikeDataReader(application)
    private val profileRepository = UserProfileRepository(application)
    private val workoutRepository = WorkoutRepository(AppDatabase.getInstance(application))
    private val workoutTracker = WorkoutTracker(UserProfile())

    private val _metrics = MutableStateFlow(BikeMetrics.EMPTY)
    val metrics: StateFlow<BikeMetrics> = _metrics.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    val isWorkoutActive: StateFlow<Boolean> = workoutTracker.isActive
    val workoutStats: StateFlow<WorkoutStats> = workoutTracker.currentStats

    private var readJob: Job? = null
    private var profileJob: Job? = null

    init {
        // Keep workout tracker updated with profile changes
        profileJob = viewModelScope.launch {
            profileRepository.profile.collect { profile ->
                workoutTracker.updateProfile(profile)
            }
        }

        // Auto-connect on init
        connect()
    }

    fun connect() {
        viewModelScope.launch {
            try {
                _error.value = null
                val success = bikeDataReader.bind()
                _isConnected.value = success
                if (success) {
                    startReading()
                } else {
                    _error.value = "Failed to bind to AffernetService"
                }
            } catch (e: Exception) {
                _error.value = "Error: ${e.message}"
                _isConnected.value = false
            }
        }
    }

    fun disconnect() {
        readJob?.cancel()
        readJob = null
        bikeDataReader.unbind()
        _isConnected.value = false
        _metrics.value = BikeMetrics.EMPTY
    }

    private fun startReading() {
        readJob?.cancel()
        readJob = viewModelScope.launch {
            while (isActive) {
                try {
                    val data = bikeDataReader.read()
                    if (data != null) {
                        _metrics.value = data
                        workoutTracker.onMetrics(data)
                        _error.value = null

                        // Check if workout ended naturally
                        if (!workoutTracker.isActive.value) {
                            workoutTracker.getCompletedWorkout()?.let { workout ->
                                if (workout.durationSeconds > 60) { // Only save if > 1 min
                                    workoutRepository.saveWorkout(workout)
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    _error.value = "Read error: ${e.message}"
                }
                delay(100) // 10Hz polling
            }
        }
    }

    fun startWorkout() {
        workoutTracker.forceStart()
    }

    fun endWorkout() {
        val workout = workoutTracker.forceEnd()
        workout?.let {
            if (it.durationSeconds > 60) { // Only save if > 1 min
                viewModelScope.launch {
                    workoutRepository.saveWorkout(it)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        disconnect()
        profileJob?.cancel()
    }
}
