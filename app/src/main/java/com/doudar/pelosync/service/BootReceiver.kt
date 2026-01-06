package com.doudar.pelosync.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.doudar.pelosync.mqtt.MqttSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BootReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d(TAG, "Boot completed, checking auto-start setting")

            CoroutineScope(Dispatchers.IO).launch {
                val settings = MqttSettingsRepository(context).settings.first()

                if (settings.autoConnect) {
                    Log.d(TAG, "Auto-connect enabled, starting service")
                    startService(context)
                } else {
                    Log.d(TAG, "Auto-connect disabled, not starting service")
                }
            }
        }
    }

    private fun startService(context: Context) {
        val serviceIntent = Intent(context, PeloSyncService::class.java).apply {
            action = PeloSyncService.ACTION_START
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }
}
