package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.mutableStateOf
import com.example.alerts.NotificationHelper
import com.example.ui.DhahabApp
import com.example.ui.viewmodel.GoldViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: GoldViewModel by viewModels()
    private val requestedTabState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        requestedTabState.value = intent?.getStringExtra("open_tab")

        setContent {
            DhahabApp(
                viewModel = viewModel,
                initialTabRoute = requestedTabState.value,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra("open_tab")?.let { tab ->
            requestedTabState.value = tab
        }
    }
}
