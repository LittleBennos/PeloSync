package com.doudar.pelosync.mqtt

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.mqttSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "mqtt_settings")

data class MqttSettings(
    val brokerAddress: String = "",
    val brokerPort: Int = 1883,
    val useTls: Boolean = false,
    val username: String = "",
    val password: String = "",
    val clientId: String = "pelosync",
    val baseTopic: String = "pelosync",
    val deviceId: String = "bike",
    val publishIntervalMs: Int = 1000,
    val autoConnect: Boolean = false,
    val haDiscoveryEnabled: Boolean = true,
    val haDiscoveryPrefix: String = "homeassistant"
) {
    val brokerUri: String
        get() = "${if (useTls) "ssl" else "tcp"}://$brokerAddress:$brokerPort"

    val isConfigured: Boolean
        get() = brokerAddress.isNotBlank()

    fun topicFor(metric: String): String = "$baseTopic/$deviceId/$metric"
}

class MqttSettingsRepository(context: Context) {
    private val dataStore = context.mqttSettingsDataStore

    private object Keys {
        val BROKER_ADDRESS = stringPreferencesKey("broker_address")
        val BROKER_PORT = intPreferencesKey("broker_port")
        val USE_TLS = booleanPreferencesKey("use_tls")
        val USERNAME = stringPreferencesKey("username")
        val PASSWORD = stringPreferencesKey("password")
        val CLIENT_ID = stringPreferencesKey("client_id")
        val BASE_TOPIC = stringPreferencesKey("base_topic")
        val DEVICE_ID = stringPreferencesKey("device_id")
        val PUBLISH_INTERVAL_MS = intPreferencesKey("publish_interval_ms")
        val AUTO_CONNECT = booleanPreferencesKey("auto_connect")
        val HA_DISCOVERY_ENABLED = booleanPreferencesKey("ha_discovery_enabled")
        val HA_DISCOVERY_PREFIX = stringPreferencesKey("ha_discovery_prefix")
    }

    val settings: Flow<MqttSettings> = dataStore.data.map { prefs ->
        MqttSettings(
            brokerAddress = prefs[Keys.BROKER_ADDRESS] ?: "",
            brokerPort = prefs[Keys.BROKER_PORT] ?: 1883,
            useTls = prefs[Keys.USE_TLS] ?: false,
            username = prefs[Keys.USERNAME] ?: "",
            password = prefs[Keys.PASSWORD] ?: "",
            clientId = prefs[Keys.CLIENT_ID] ?: "pelosync",
            baseTopic = prefs[Keys.BASE_TOPIC] ?: "pelosync",
            deviceId = prefs[Keys.DEVICE_ID] ?: "bike",
            publishIntervalMs = prefs[Keys.PUBLISH_INTERVAL_MS] ?: 1000,
            autoConnect = prefs[Keys.AUTO_CONNECT] ?: false,
            haDiscoveryEnabled = prefs[Keys.HA_DISCOVERY_ENABLED] ?: true,
            haDiscoveryPrefix = prefs[Keys.HA_DISCOVERY_PREFIX] ?: "homeassistant"
        )
    }

    suspend fun updateSettings(settings: MqttSettings) {
        dataStore.edit { prefs ->
            prefs[Keys.BROKER_ADDRESS] = settings.brokerAddress
            prefs[Keys.BROKER_PORT] = settings.brokerPort
            prefs[Keys.USE_TLS] = settings.useTls
            prefs[Keys.USERNAME] = settings.username
            prefs[Keys.PASSWORD] = settings.password
            prefs[Keys.CLIENT_ID] = settings.clientId
            prefs[Keys.BASE_TOPIC] = settings.baseTopic
            prefs[Keys.DEVICE_ID] = settings.deviceId
            prefs[Keys.PUBLISH_INTERVAL_MS] = settings.publishIntervalMs
            prefs[Keys.AUTO_CONNECT] = settings.autoConnect
            prefs[Keys.HA_DISCOVERY_ENABLED] = settings.haDiscoveryEnabled
            prefs[Keys.HA_DISCOVERY_PREFIX] = settings.haDiscoveryPrefix
        }
    }

    suspend fun updateBroker(address: String, port: Int, useTls: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.BROKER_ADDRESS] = address
            prefs[Keys.BROKER_PORT] = port
            prefs[Keys.USE_TLS] = useTls
        }
    }

    suspend fun updateCredentials(username: String, password: String) {
        dataStore.edit { prefs ->
            prefs[Keys.USERNAME] = username
            prefs[Keys.PASSWORD] = password
        }
    }

    suspend fun updateAutoConnect(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.AUTO_CONNECT] = enabled
        }
    }
}
