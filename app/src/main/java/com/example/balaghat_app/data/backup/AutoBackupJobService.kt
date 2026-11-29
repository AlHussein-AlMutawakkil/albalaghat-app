package com.example.balaghat_app.data.backup

import android.app.job.JobParameters
import android.app.job.JobService
import com.example.balaghat_app.domain.repository.PreferencesRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AutoBackupJobEntryPoint {
    fun preferencesRepository(): PreferencesRepository
    fun autoBackupRunner(): AutoBackupRunner
}

/**
 * Periodic system JobService running automatic backups in the background using Android JobScheduler.
 */
class AutoBackupJobService : JobService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        activeJob?.cancel()
        activeJob = serviceScope.launch {
            val needsRetry = runCatching {
                val entryPoint = EntryPointAccessors.fromApplication(
                    applicationContext,
                    AutoBackupJobEntryPoint::class.java
                )
                val prefs = entryPoint.preferencesRepository().preferences.first()
                if (!prefs.autoBackupEnabled || prefs.autoBackupFolderUri.isNullOrBlank()) {
                    false
                } else {
                    entryPoint.autoBackupRunner().runAutoBackup(force = false) is AutoBackupRunResult.Failed
                }
            }.getOrDefault(false)
            jobFinished(params, needsRetry)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        activeJob?.cancel()
        return true
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
