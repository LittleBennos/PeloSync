package com.doudar.pelosync.mqtt

import org.json.JSONArray
import org.json.JSONObject

class HomeAssistantDiscovery(
    private val clientManager: MqttClientManager,
    private var settings: MqttSettings
) {
    companion object {
        private const val MANUFACTURER = "Peloton"
        private const val MODEL = "Bike+"
    }

    fun updateSettings(newSettings: MqttSettings) {
        settings = newSettings
    }

    fun publishDiscoveryConfigs() {
        if (!clientManager.isConnected) return

        val deviceInfo = createDeviceInfo()

        // Sensors
        publishSensorConfig("power", "Power", "W", "power", deviceInfo)
        publishSensorConfig("cadence", "Cadence", "RPM", null, deviceInfo, icon = "mdi:rotate-right")
        publishSensorConfig("resistance", "Resistance", "%", null, deviceInfo, icon = "mdi:gauge")
        publishSensorConfig("speed", "Speed", "km/h", "speed", deviceInfo)
        publishSensorConfig("calories", "Calories", "kcal", "energy", deviceInfo)
        publishSensorConfig("calories_total", "Total Calories", "kcal", "energy", deviceInfo)
        publishSensorConfig("workout_duration", "Workout Duration", "s", "duration", deviceInfo)

        // Binary sensor for workout state
        publishBinarySensorConfig("workout_active", "Workout Active", deviceInfo)

        // Diagnostics
        publishDiagnosticSensorConfig("diagnostics/firmware", "Firmware Version", deviceInfo)
        publishDiagnosticSensorConfig("diagnostics/serial", "Serial Number", deviceInfo)
    }

    private fun createDeviceInfo(): JSONObject {
        return JSONObject().apply {
            put("identifiers", JSONArray().put("pelosync_${settings.deviceId}"))
            put("name", "PeloSync ${settings.deviceId.replaceFirstChar { it.uppercase() }}")
            put("manufacturer", MANUFACTURER)
            put("model", MODEL)
            put("sw_version", "1.0.0")
        }
    }

    private fun publishSensorConfig(
        metric: String,
        name: String,
        unit: String,
        deviceClass: String?,
        deviceInfo: JSONObject,
        icon: String? = null
    ) {
        val uniqueId = "pelosync_${settings.deviceId}_$metric"
        val stateTopic = settings.topicFor(metric)
        val availabilityTopic = settings.topicFor("availability")

        val config = JSONObject().apply {
            put("name", name)
            put("unique_id", uniqueId)
            put("state_topic", stateTopic)
            put("availability_topic", availabilityTopic)
            put("unit_of_measurement", unit)
            deviceClass?.let { put("device_class", it) }
            icon?.let { put("icon", it) }
            put("device", deviceInfo)
        }

        val discoveryTopic = "${settings.haDiscoveryPrefix}/sensor/$uniqueId/config"
        clientManager.publishRetained(discoveryTopic, config.toString())
    }

    private fun publishBinarySensorConfig(
        metric: String,
        name: String,
        deviceInfo: JSONObject
    ) {
        val uniqueId = "pelosync_${settings.deviceId}_$metric"
        val stateTopic = settings.topicFor(metric)
        val availabilityTopic = settings.topicFor("availability")

        val config = JSONObject().apply {
            put("name", name)
            put("unique_id", uniqueId)
            put("state_topic", stateTopic)
            put("availability_topic", availabilityTopic)
            put("payload_on", "true")
            put("payload_off", "false")
            put("device_class", "running")
            put("icon", "mdi:bike")
            put("device", deviceInfo)
        }

        val discoveryTopic = "${settings.haDiscoveryPrefix}/binary_sensor/$uniqueId/config"
        clientManager.publishRetained(discoveryTopic, config.toString())
    }

    private fun publishDiagnosticSensorConfig(
        metric: String,
        name: String,
        deviceInfo: JSONObject
    ) {
        val uniqueId = "pelosync_${settings.deviceId}_${metric.replace("/", "_")}"
        val stateTopic = settings.topicFor(metric)
        val availabilityTopic = settings.topicFor("availability")

        val config = JSONObject().apply {
            put("name", name)
            put("unique_id", uniqueId)
            put("state_topic", stateTopic)
            put("availability_topic", availabilityTopic)
            put("entity_category", "diagnostic")
            put("device", deviceInfo)
        }

        val discoveryTopic = "${settings.haDiscoveryPrefix}/sensor/$uniqueId/config"
        clientManager.publishRetained(discoveryTopic, config.toString())
    }

    fun removeDiscoveryConfigs() {
        if (!clientManager.isConnected) return

        val metrics = listOf(
            "sensor/power", "sensor/cadence", "sensor/resistance", "sensor/speed",
            "sensor/calories", "sensor/calories_total", "sensor/workout_duration",
            "binary_sensor/workout_active",
            "sensor/diagnostics_firmware", "sensor/diagnostics_serial"
        )

        metrics.forEach { metric ->
            val uniqueId = "pelosync_${settings.deviceId}_${metric.substringAfter("/")}"
            val discoveryTopic = "${settings.haDiscoveryPrefix}/$metric/$uniqueId/config"
            clientManager.publishRetained(discoveryTopic, "")
        }
    }
}
