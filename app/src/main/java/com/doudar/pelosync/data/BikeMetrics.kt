package com.doudar.pelosync.data

data class BikeMetrics(
    val power: Int = 0,           // Watts
    val cadence: Int = 0,         // RPM
    val resistance: Int = 0,      // 0-100
    val speed: Float = 0f,        // km/h (calculated)
    val timestamp: Long = System.currentTimeMillis()
) {
    companion object {
        val EMPTY = BikeMetrics()
    }
}
