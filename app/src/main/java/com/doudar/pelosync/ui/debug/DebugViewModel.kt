package com.doudar.pelosync.ui.debug

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.doudar.pelosync.data.BikeMetrics
import com.doudar.pelosync.sensor.BikeDataReader
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class DebugViewModel(application: Application) : AndroidViewModel(application) {

    private val bikeDataReader = BikeDataReader(application)

    private val _metrics = MutableStateFlow(BikeMetrics.EMPTY)
    val metrics: StateFlow<BikeMetrics> = _metrics.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var readJob: Job? = null

    init {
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
                        _error.value = null
                    }
                } catch (e: Exception) {
                    _error.value = "Read error: ${e.message}"
                }
                delay(100) // 10Hz polling
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        disconnect()
    }
}
