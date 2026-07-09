package com.example.voice

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class BluetoothIntercomManager(private val context: Context) {
    private val TAG = "BluetoothIntercom"
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _isBluetoothScoActive = MutableStateFlow(false)
    val isBluetoothScoActive: StateFlow<Boolean> = _isBluetoothScoActive

    private val _isHeadsetConnected = MutableStateFlow(false)
    val isHeadsetConnected: StateFlow<Boolean> = _isHeadsetConnected

    private var isReceiverRegistered = false

    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action ?: return
            Log.d(TAG, "Bluetooth event received: $action")

            when (action) {
                AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED -> {
                    val state = intent.getIntExtra(
                        AudioManager.EXTRA_SCO_AUDIO_STATE,
                        AudioManager.SCO_AUDIO_STATE_DISCONNECTED
                    )
                    Log.d(TAG, "Bluetooth SCO State changed: $state")
                    when (state) {
                        AudioManager.SCO_AUDIO_STATE_CONNECTED -> {
                            _isBluetoothScoActive.value = true
                            audioManager.isBluetoothScoOn = true
                            Log.i(TAG, "Bluetooth SCO connected and routed.")
                        }
                        AudioManager.SCO_AUDIO_STATE_DISCONNECTED,
                        AudioManager.SCO_AUDIO_STATE_ERROR -> {
                            _isBluetoothScoActive.value = false
                            audioManager.isBluetoothScoOn = false
                            Log.i(TAG, "Bluetooth SCO disconnected.")
                        }
                    }
                }
                Intent.ACTION_HEADSET_PLUG -> {
                    val state = intent.getIntExtra("state", 0)
                    _isHeadsetConnected.value = (state == 1)
                    Log.d(TAG, "Wired Headset status: ${state == 1}")
                }
            }
        }
    }

    fun startBluetoothRouting() {
        if (!hasBluetoothPermission()) {
            Log.w(TAG, "Missing Bluetooth permissions to start SCO routing.")
            return
        }

        try {
            registerBluetoothReceiver()

            // Request Bluetooth SCO connection for two-way clear motorcycle intercom communication
            if (audioManager.isBluetoothScoAvailableOffCall) {
                Log.d(TAG, "Starting Bluetooth SCO audio route...")
                audioManager.startBluetoothSco()
                audioManager.isBluetoothScoOn = true
            } else {
                Log.w(TAG, "Bluetooth SCO is not available on this device.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start Bluetooth routing", e)
        }
    }

    fun stopBluetoothRouting() {
        try {
            Log.d(TAG, "Stopping Bluetooth SCO audio route...")
            audioManager.stopBluetoothSco()
            audioManager.isBluetoothScoOn = false
            _isBluetoothScoActive.value = false
            unregisterBluetoothReceiver()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop Bluetooth routing", e)
        }
    }

    private fun registerBluetoothReceiver() {
        if (!isReceiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED)
                addAction(Intent.ACTION_HEADSET_PLUG)
            }
            context.registerReceiver(bluetoothReceiver, filter)
            isReceiverRegistered = true
            Log.d(TAG, "Registered Bluetooth receivers.")
        }
    }

    private fun unregisterBluetoothReceiver() {
        if (isReceiverRegistered) {
            try {
                context.unregisterReceiver(bluetoothReceiver)
            } catch (e: Exception) {
                Log.e(TAG, "Error unregistering Bluetooth receiver", e)
            }
            isReceiverRegistered = false
            Log.d(TAG, "Unregistered Bluetooth receivers.")
        }
    }

    private fun hasBluetoothPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
