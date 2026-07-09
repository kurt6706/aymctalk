package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MainDashboard
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.VoiceViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: VoiceViewModel by viewModels()

    private val disconnectReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "AYMC_ROOM_DISCONNECTED") {
                viewModel.leaveActiveRoom()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val filter = IntentFilter("AYMC_ROOM_DISCONNECTED")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(disconnectReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(disconnectReceiver, filter)
        }

        setContent {
            MyApplicationTheme {
                val currentUser by viewModel.currentUser.collectAsState()

                Surface(modifier = Modifier.fillMaxSize()) {
                    if (currentUser == null) {
                        LoginScreen(viewModel = viewModel) {
                            // Navigation transitions automatically
                        }
                    } else {
                        MainDashboard(viewModel = viewModel) {
                            // Logout transitions automatically
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(disconnectReceiver)
        } catch (e: Exception) {
            // Silent block
        }
    }
}
