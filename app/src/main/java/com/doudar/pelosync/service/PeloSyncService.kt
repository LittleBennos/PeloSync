package com.doudar.pelosync.service

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.util.Log
import com.doudar.pelosync.data.*
import com.doudar.pelosync.mqtt.*
import com.doudar.pelosync.sensor.BikeDataReader
import com.doudar.pelosync.workout.WorkoutRepository
import com.doudar.pelosync.workout.WorkoutStats
import com.doudar.pelosync.workout.WorkoutTracker
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class PeloSyncService : Service() {

    companion object {
        private const val TAG = "PeloSyncService"
        const val ACTION_START = "com.doudar.pelosync.START"
        const val ACTION_STOP = "com.doudar.pelosync.STOP"
    }

    private val binder = LocalBinder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // Components
    private lateinit var bikeDataReader: BikeDataReader
    private lateinit var workoutTracker: WorkoutTracker
    private lateinit var workoutRepository: WorkoutRepository
    private lateinit var mqttClientManager: MqttClientManager
    private lateinit var mqttPublisher: MqttPublisher
    private lateinit var haDiscovery: HomeAssistantDiscovery
    private lateinit var notification: ServiceNotification
    private lateinit var mqttSettingsRepository: MqttSettingsRepository
    private lateinit var userProfileRepository: UserProfileRepository

    // State
    private val _metrics = MutableStateFlow(BikeMetrics.EMPTY)
    val metrics: StateFlow<BikeMetrics> = _metrics.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    val isWorkoutActive: StateFlow<Boolean>
        get() = workoutTracker.isActive

    val workoutStats: StateFlow<WorkoutStats>
        get() = workoutTracker.currentStats

    val mqttConnectionState: StateFlow<MqttClientManager.ConnectionState>
        get() = mqttClientManager.connectionState

    // Jobs
    private var readJob: Job? = null
    private var publishJob: Job? = null
    private var lastPublishTime = 0L
    private var mqttSettings = MqttSettings()
    private var totalLifetimeCalories = 0f

    inner class LocalBinder : Binder() {
        fun getService(): PeloSyncService = this@PeloSyncService
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service created")

        // Initialize components
        bikeDataReader = BikeDataReader(this)
        workoutTracker = WorkoutTracker(UserProfile())
        workoutRepository = WorkoutRepository(AppDatabase.getInstance(this))
        mqttClientManager = MqttClientManager(this)
        mqttPublisher = MqttPublisher(mqttClientManager, MqttSettings())
        haDiscovery = HomeAssistantDiscovery(mqttClientManager, MqttSettings())
        notification = ServiceNotification(this)
        mqttSettingsRepository = MqttSettingsRepository(this)
        userProfileRepository = UserProfileRepository(this)

        // Observe settings changes
        scope.launch {
            mqttSettingsRepository.settings.collect { settings ->
                mqttSettings = settings
                mqttClientManager.updateSettings(settings)
                mqttPublisher.updateSettings(settings)
                haDiscovery.updateSettings(settings)
            }
        }

        // Observe profile changes
        scope.launch {
            userProfileRepository.profile.collect { profile ->
                workoutTracker.updateProfile(profile)
            }
        }

        // Track total calories
        scope.launch {
            workoutRepository.getTotalCalories().collect { total ->
                totalLifetimeCalories = total ?: 0f
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                startForegroundService()
            }
        }
        return START_STICKY
    }

    private fun startForegroundService() {
        Log.d(TAG, "Starting foreground service")

        val initialNotification = notification.createNotification(
            BikeMetrics.EMPTY,
            null,
            isWorkoutActive = false,
            isMqttConnected = false
        )
        startForeground(ServiceNotification.NOTIFICATION_ID, initialNotification)

        // Connect to bike
        scope.launch {
            connectToBike()
        }

        // Auto-connect MQTT if enabled
        scope.launch {
            mqttSettingsRepository.settings.first().let { settings ->
                if (settings.autoConnect && settings.isConfigured) {
                    mqttClientManager.connect()

                    // Send discovery if enabled
                    if (settings.haDiscoveryEnabled) {
                        delay(1000) // Wait for connection
                        if (mqttClientManager.isConnected) {
                            haDiscovery.publishDiscoveryConfigs()
                        }
                    }
                }
            }
        }
    }

    private suspend fun connectToBike() {
        try {
            val success = bikeDataReader.bind()
            _isConnected.value = success
            if (success) {
                startReading()
            } else {
                Log.e(TAG, "Failed to bind to AffernetService")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error connecting to bike", e)
            _isConnected.value = false
        }
    }

    private fun startReading() {
        readJob?.cancel()
        readJob = scope.launch {
            while (isActive) {
                try {
                    val data = bikeDataReader.read()
                    if (data != null) {
                        _metrics.value = data
                        workoutTracker.onMetrics(data)

                        // Update notification
                        notification.updateNotification(
                            data,
                            workoutTracker.currentStats.value,
                            workoutTracker.isActive.value,
                            mqttClientManager.isConnected
                        )

                        // Publish to MQTT at configured interval
                        val now = System.currentTimeMillis()
                        if (mqttClientManager.isConnected &&
                            now - lastPublishTime >= mqttSettings.publishIntervalMs
                        ) {
                            publishMetrics(data)
                            lastPublishTime = now
                        }

                        // Check if workout ended naturally
                        if (!workoutTracker.isActive.value) {
                            workoutTracker.getCompletedWorkout()?.let { workout ->
                                if (workout.durationSeconds > 60) {
                                    workoutRepository.saveWorkout(workout)
                                    mqttPublisher.publishWorkoutSummary(workout)
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error reading bike data", e)
                }
                delay(100) // 10Hz
            }
        }
    }

    private fun publishMetrics(metrics: BikeMetrics) {
        mqttPublisher.publishMetrics(metrics)
        mqttPublisher.publishWorkoutState(
            workoutTracker.isActive.value,
            workoutTracker.currentStats.value,
            totalLifetimeCalories + workoutTracker.currentStats.value.calories
        )
    }

    fun connectMqtt() {
        scope.launch {
            mqttClientManager.connect()
            if (mqttClientManager.isConnected && mqttSettings.haDiscoveryEnabled) {
                haDiscovery.publishDiscoveryConfigs()
            }
        }
    }

    fun disconnectMqtt() {
        mqttClientManager.disconnect()
    }

    fun startWorkout() {
        workoutTracker.forceStart()
    }

    fun endWorkout() {
        val workout = workoutTracker.forceEnd()
        workout?.let {
            if (it.durationSeconds > 60) {
                scope.launch {
                    workoutRepository.saveWorkout(it)
                    mqttPublisher.publishWorkoutSummary(it)
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder {
        return binder
    }

    override fun onDestroy() {
        Log.d(TAG, "Service destroyed")
        readJob?.cancel()
        publishJob?.cancel()

        mqttClientManager.disconnect()
        bikeDataReader.unbind()
        scope.cancel()

        super.onDestroy()
    }
}
