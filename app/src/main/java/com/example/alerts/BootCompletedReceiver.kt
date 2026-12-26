package com.example.alerts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.PreferencesStore

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = PreferencesStore(context)
            if (prefs.loadAlertSettings().alertsEnabled) {
                AlertScheduler.schedulePeriodicCheck(context)
            }
        }
    }
}
