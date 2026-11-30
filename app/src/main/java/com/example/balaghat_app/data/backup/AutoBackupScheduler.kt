package com.example.balaghat_app.data.backup

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import com.example.balaghat_app.domain.model.AutoBackupFrequency
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AutoBackupScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context
) {

    fun syncSchedule(
        enabled: Boolean,
        frequency: AutoBackupFrequency,
        @Suppress("UNUSED_PARAMETER") hasFolder: Boolean = true
    ) {
        val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
        if (!enabled) {
            scheduler.cancel(BACKUP_JOB_ID)
            return
        }

        val intervalMillis = TimeUnit.HOURS.toMillis(frequency.intervalHours)
        val component = ComponentName(context, AutoBackupJobService::class.java)
        val jobInfo = JobInfo.Builder(BACKUP_JOB_ID, component)
            .setPeriodic(intervalMillis)
            .setPersisted(true)
            .setRequiresBatteryNotLow(true)
            .build()

        scheduler.schedule(jobInfo)
    }

    companion object {
        const val BACKUP_JOB_ID = 9401
    }
}
