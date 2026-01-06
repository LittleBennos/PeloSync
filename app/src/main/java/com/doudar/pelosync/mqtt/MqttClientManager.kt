package com.doudar.pelosync.mqtt

import android.content.Context
import android.util.Log
import info.mqtt.android.service.MqttAndroidClient
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.eclipse.paho.client.mqttv3.*

class MqttClientManager(private val context: Context) {

    companion object {
        private const val TAG = "MqttClientManager"
        private const val RECONNECT_DELAY_MS = 5000L
        private const val MAX_RECONNECT_ATTEMPTS = 10
    }

    private var client: MqttAndroidClient? = null
    private var settings: MqttSettings = MqttSettings()
    private var reconnectJob: Job? = null
    private var reconnectAttempts = 0

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    enum class ConnectionState {
        DISCONNECTED,
        CONNECTING,
        CONNECTED,
        RECONNECTING
    }

    fun updateSettings(newSettings: MqttSettings) {
        settings = newSettings
    }

    suspend fun connect(): Boolean = withContext(Dispatchers.IO) {
        if (!settings.isConfigured) {
            _lastError.value = "Broker not configured"
            return@withContext false
        }

        _connectionState.value = ConnectionState.CONNECTING
        _lastError.value = null
        reconnectAttempts = 0

        try {
            disconnect()

            val clientId = "${settings.clientId}_${System.currentTimeMillis()}"
            client = MqttAndroidClient(context, settings.brokerUri, clientId).apply {
                setCallback(createCallback())
            }

            val options = MqttConnectOptions().apply {
                isCleanSession = true
                connectionTimeout = 10
                keepAliveInterval = 30
                isAutomaticReconnect = false // We handle reconnect ourselves

                if (settings.username.isNotBlank()) {
                    userName = settings.username
                    password = settings.password.toCharArray()
                }

                // Set last will for availability
                setWill(
                    settings.topicFor("availability"),
                    "offline".toByteArray(),
                    1,
                    true
                )
            }

            suspendCancellableCoroutine { continuation ->
                client?.connect(options, null, object : IMqttActionListener {
                    override fun onSuccess(asyncActionToken: IMqttToken?) {
                        Log.d(TAG, "Connected to ${settings.brokerUri}")
                        _connectionState.value = ConnectionState.CONNECTED
                        reconnectAttempts = 0

                        // Publish online status
                        publishAvailability(true)

                        if (continuation.isActive) {
                            continuation.resume(true) {}
                        }
                    }

                    override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                        Log.e(TAG, "Connection failed", exception)
                        _lastError.value = exception?.message ?: "Connection failed"
                        _connectionState.value = ConnectionState.DISCONNECTED

                        if (continuation.isActive) {
                            continuation.resume(false) {}
                        }
                    }
                })
            }
        } catch (e: Exception) {
            Log.e(TAG, "Connect error", e)
            _lastError.value = e.message
            _connectionState.value = ConnectionState.DISCONNECTED
            false
        }
    }

    fun disconnect() {
        reconnectJob?.cancel()
        reconnectJob = null

        client?.let { mqttClient ->
            try {
                if (mqttClient.isConnected) {
                    // Publish offline before disconnect
                    publishAvailability(false)
                    mqttClient.disconnect()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Disconnect error", e)
            }
            try {
                mqttClient.close()
            } catch (e: Exception) {
                Log.w(TAG, "Close error", e)
            }
        }
        client = null
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    fun publish(topic: String, payload: String, qos: Int = 0, retained: Boolean = false): Boolean {
        val mqttClient = client ?: return false
        if (!mqttClient.isConnected) return false

        return try {
            val message = MqttMessage(payload.toByteArray()).apply {
                this.qos = qos
                this.isRetained = retained
            }
            mqttClient.publish(topic, message)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Publish error for $topic", e)
            false
        }
    }

    fun publishRetained(topic: String, payload: String): Boolean {
        return publish(topic, payload, qos = 1, retained = true)
    }

    private fun publishAvailability(online: Boolean) {
        val topic = settings.topicFor("availability")
        val payload = if (online) "online" else "offline"
        publish(topic, payload, qos = 1, retained = true)
    }

    private fun createCallback() = object : MqttCallback {
        override fun connectionLost(cause: Throwable?) {
            Log.w(TAG, "Connection lost", cause)
            _connectionState.value = ConnectionState.DISCONNECTED
            _lastError.value = cause?.message ?: "Connection lost"
            scheduleReconnect()
        }

        override fun messageArrived(topic: String?, message: MqttMessage?) {
            // Not subscribing to anything currently
        }

        override fun deliveryComplete(token: IMqttDeliveryToken?) {
            // Delivery confirmed
        }
    }

    private fun scheduleReconnect() {
        if (reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
            Log.w(TAG, "Max reconnect attempts reached")
            _lastError.value = "Max reconnect attempts reached"
            return
        }

        reconnectJob?.cancel()
        reconnectJob = CoroutineScope(Dispatchers.IO).launch {
            _connectionState.value = ConnectionState.RECONNECTING
            reconnectAttempts++

            val delay = RECONNECT_DELAY_MS * reconnectAttempts
            Log.d(TAG, "Reconnecting in ${delay}ms (attempt $reconnectAttempts)")
            delay(delay)

            if (isActive) {
                connect()
            }
        }
    }

    val isConnected: Boolean
        get() = client?.isConnected == true
}
