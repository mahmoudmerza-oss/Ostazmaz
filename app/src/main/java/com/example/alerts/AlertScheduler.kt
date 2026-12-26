package com.example.alerts

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context

object AlertScheduler {
    private const val JOB_ID = 4201
    private const val INTERVAL_MS = 15L * 60L * 1000L // 15 minutes (Android minimum periodic interval)

    fun schedulePeriodicCheck(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return
        val component = ComponentName(context, GoldAlertJobService::class.java)
        val jobInfo = JobInfo.Builder(JOB_ID, component)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(INTERVAL_MS)
            .setPersisted(true)
            .build()
        runCatching { scheduler.schedule(jobInfo) }
    }

    fun cancelPeriodicCheck(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return
        runCatching { scheduler.cancel(JOB_ID) }
    }
}
