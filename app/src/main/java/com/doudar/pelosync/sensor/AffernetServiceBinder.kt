package com.doudar.pelosync.sensor

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Binds to Peloton's AffernetService for sensor data access.
 */
class AffernetServiceBinder(private val context: Context) {

    companion object {
        private const val TAG = "AffernetBinder"
        const val SERVICE_ACTION = "com.onepeloton.affernetservice.IBikeInterface"
        const val SERVICE_PACKAGE = "com.onepeloton.affernetservice"
        const val SERVICE_CLASS = "com.onepeloton.affernetservice.AffernetService"
    }

    private var binder: IBinder? = null
    private var serviceConnection: ServiceConnection? = null

    val isConnected: Boolean
        get() = binder != null

    suspend fun bind(): IBinder = suspendCancellableCoroutine { continuation ->
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                Log.d(TAG, "Connected to AffernetService")
                if (service != null) {
                    binder = service
                    continuation.resume(service)
                } else {
                    continuation.resumeWithException(
                        Exception("AffernetService returned null binder")
                    )
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                Log.d(TAG, "Disconnected from AffernetService")
                binder = null
            }

            override fun onBindingDied(name: ComponentName?) {
                Log.e(TAG, "Binding died for AffernetService")
                binder = null
            }

            override fun onNullBinding(name: ComponentName?) {
                Log.e(TAG, "Null binding from AffernetService")
                if (continuation.isActive) {
                    continuation.resumeWithException(
                        Exception("AffernetService returned null binding")
                    )
                }
            }
        }

        serviceConnection = connection

        val intent = Intent(SERVICE_ACTION).apply {
            setClassName(SERVICE_PACKAGE, SERVICE_CLASS)
        }

        val bound = try {
            context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
        } catch (e: SecurityException) {
            Log.e(TAG, "Security exception binding to AffernetService", e)
            false
        }

        if (!bound) {
            continuation.resumeWithException(
                Exception("Failed to bind to AffernetService - service not found or permission denied")
            )
        }

        continuation.invokeOnCancellation {
            unbind()
        }
    }

    fun unbind() {
        serviceConnection?.let {
            try {
                context.unbindService(it)
            } catch (e: Exception) {
                Log.w(TAG, "Error unbinding service", e)
            }
        }
        serviceConnection = null
        binder = null
    }

    fun getBinder(): IBinder? = binder
}
