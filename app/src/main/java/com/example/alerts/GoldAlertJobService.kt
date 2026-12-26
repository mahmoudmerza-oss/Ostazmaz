package com.example.alerts

import android.app.job.JobParameters
import android.app.job.JobService
import com.example.data.local.GoldDatabase
import com.example.data.local.PreferencesStore
import com.example.data.repository.GoldRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class GoldAlertJobService : JobService() {
    private var serviceScope: CoroutineScope? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        serviceScope = scope
        scope.launch {
            val shouldReschedule = runCatching {
                val prefs = PreferencesStore(applicationContext)
                if (!prefs.loadAlertSettings().alertsEnabled) {
                    return@runCatching false
                }
                val db = GoldDatabase.getInstance(applicationContext)
                val repo = GoldRepository(applicationContext, db, prefs)
                repo.refreshPrices(allowAlerts = true)
                false
            }.getOrDefault(true)
            jobFinished(params, shouldReschedule)
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        serviceScope?.cancel()
        serviceScope = null
        return true
    }
}
