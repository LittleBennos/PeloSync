package com.doudar.pelosync.ui.settings

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.doudar.pelosync.mqtt.*
import com.doudar.pelosync.service.PeloSyncService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = MqttSettingsRepository(application)
    private val mqttClientManager = MqttClientManager(application)
    private val haDiscovery = HomeAssistantDiscovery(mqttClientManager, MqttSettings())

    val settings = settingsRepository.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        MqttSettings()
    )

    val connectionState = mqttClientManager.connectionState
    val lastError = mqttClientManager.lastError

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { newSettings ->
                mqttClientManager.updateSettings(newSettings)
                haDiscovery.updateSettings(newSettings)
            }
        }

        // Check service status periodically
        viewModelScope.launch {
            while (true) {
                _isServiceRunning.value = isServiceRunning()
                delay(2000)
            }
        }
    }

    private fun isServiceRunning(): Boolean {
        val manager = getApplication<Application>()
            .getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        @Suppress("DEPRECATION")
        for (service in manager.getRunningServices(Int.MAX_VALUE)) {
            if (PeloSyncService::class.java.name == service.service.className) {
                return true
            }
        }
        return false
    }

    fun startService() {
        val context = getApplication<Application>()
        val intent = Intent(context, PeloSyncService::class.java).apply {
            action = PeloSyncService.ACTION_START
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
        _isServiceRunning.value = true
    }

    fun stopService() {
        val context = getApplication<Application>()
        val intent = Intent(context, PeloSyncService::class.java).apply {
            action = PeloSyncService.ACTION_STOP
        }
        context.startService(intent)
        _isServiceRunning.value = false
    }

    fun connect() {
        viewModelScope.launch {
            mqttClientManager.connect()
        }
    }

    fun disconnect() {
        mqttClientManager.disconnect()
    }

    fun sendDiscoveryConfig() {
        haDiscovery.publishDiscoveryConfigs()
    }

    fun updateBrokerAddress(address: String) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateBroker(address, current.brokerPort, current.useTls)
        }
    }

    fun updateBrokerPort(port: Int) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateBroker(current.brokerAddress, port, current.useTls)
        }
    }

    fun updateUseTls(useTls: Boolean) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateBroker(current.brokerAddress, current.brokerPort, useTls)
        }
    }

    fun updateUsername(username: String) {
        viewModelScope.launch {
            settingsRepository.updateCredentials(username, settings.value.password)
        }
    }

    fun updatePassword(password: String) {
        viewModelScope.launch {
            settingsRepository.updateCredentials(settings.value.username, password)
        }
    }

    fun updateBaseTopic(topic: String) {
        viewModelScope.launch {
            settingsRepository.updateSettings(settings.value.copy(baseTopic = topic))
        }
    }

    fun updateDeviceId(deviceId: String) {
        viewModelScope.launch {
            settingsRepository.updateSettings(settings.value.copy(deviceId = deviceId))
        }
    }

    fun updateHaDiscoveryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings(settings.value.copy(haDiscoveryEnabled = enabled))
        }
    }

    fun updateHaDiscoveryPrefix(prefix: String) {
        viewModelScope.launch {
            settingsRepository.updateSettings(settings.value.copy(haDiscoveryPrefix = prefix))
        }
    }

    fun updatePublishInterval(intervalMs: Int) {
        viewModelScope.launch {
            settingsRepository.updateSettings(settings.value.copy(publishIntervalMs = intervalMs))
        }
    }

    fun updateAutoConnect(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateAutoConnect(enabled)
        }
    }

    override fun onCleared() {
        super.onCleared()
        mqttClientManager.disconnect()
    }
}
