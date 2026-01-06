package com.doudar.pelosync.sensor

import android.content.Context
import android.os.Parcel
import android.util.Log
import com.doudar.pelosync.data.BikeData
import com.doudar.pelosync.data.BikeMetrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads bike metrics from AffernetService using IPC transact calls.
 */
class BikeDataReader(context: Context) {

    companion object {
        private const val TAG = "BikeDataReader"
        private const val TRANSACTION_GET_BIKE_DATA = 14

        // Speed calculation constants
        // Based on cycling physics: P = Crr*m*g*v + 0.5*Cd*A*rho*v^3
        // Simplified for indoor bike with assumed values:
        // - Rider mass: 75kg, Crr: 0.004, Cd*A: 0.4, rho: 1.225
        // - At steady state, solving for v given P
        private const val ROLLING_RESISTANCE_FACTOR = 2.94 // Crr * m * g
        private const val AERO_FACTOR = 0.245 // 0.5 * Cd * A * rho
    }

    private val binder = AffernetServiceBinder(context)

    suspend fun bind(): Boolean {
        return try {
            binder.bind()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to bind to AffernetService", e)
            false
        }
    }

    fun unbind() {
        binder.unbind()
    }

    val isConnected: Boolean
        get() = binder.isConnected

    suspend fun read(): BikeMetrics? = withContext(Dispatchers.IO) {
        val serviceBinder = binder.getBinder() ?: return@withContext null

        val parcel = Parcel.obtain()
        val parcel2 = Parcel.obtain()

        try {
            parcel.writeInterfaceToken(AffernetServiceBinder.SERVICE_ACTION)
            serviceBinder.transact(TRANSACTION_GET_BIKE_DATA, parcel, parcel2, 0)
            parcel2.readException()
            parcel2.readInt() // Status code

            val bikeData = BikeData.CREATOR.createFromParcel(parcel2)
            bikeDataToMetrics(bikeData)
        } catch (e: Exception) {
            Log.e(TAG, "Error reading bike data", e)
            null
        } finally {
            parcel.recycle()
            parcel2.recycle()
        }
    }

    private fun bikeDataToMetrics(bikeData: BikeData): BikeMetrics {
        // Power is reported as value * 100, need to divide
        val power = (bikeData.power / 100).toInt()
        val cadence = bikeData.rpm.toInt()
        val resistance = bikeData.currentResistance

        // Calculate speed from power using simplified formula
        // Real-world speed depends on many factors, this is an approximation
        val speed = calculateSpeed(power, cadence)

        return BikeMetrics(
            power = power,
            cadence = cadence,
            resistance = resistance,
            speed = speed
        )
    }

    /**
     * Calculates approximate speed from power output.
     * Uses simplified cycling physics model.
     *
     * Power equation: P = Crr*m*g*v + 0.5*Cd*A*rho*v^3
     * At higher speeds, aero drag dominates, so v ≈ (P / aero_factor)^(1/3)
     * At lower speeds, rolling resistance matters more.
     *
     * This uses Newton-Raphson iteration for accuracy.
     */
    private fun calculateSpeed(power: Int, cadence: Int): Float {
        if (power <= 0 || cadence <= 0) return 0f

        val p = power.toDouble()

        // Initial guess using cubic root (aero-dominated approximation)
        var v = kotlin.math.pow(p / AERO_FACTOR, 1.0 / 3.0)

        // Newton-Raphson iteration (2-3 iterations is enough)
        repeat(3) {
            val f = ROLLING_RESISTANCE_FACTOR * v + AERO_FACTOR * v * v * v - p
            val fPrime = ROLLING_RESISTANCE_FACTOR + 3 * AERO_FACTOR * v * v
            if (fPrime != 0.0) {
                v -= f / fPrime
            }
        }

        // Convert m/s to km/h
        val speedKmh = v * 3.6

        return speedKmh.toFloat().coerceIn(0f, 80f)
    }
}
