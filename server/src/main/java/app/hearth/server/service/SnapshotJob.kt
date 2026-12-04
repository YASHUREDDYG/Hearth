package app.hearth.server.service

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import app.hearth.core.model.BackupFrequency
import app.hearth.core.model.SnapshotConfig
import app.hearth.server.manager.SnapshotManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.*

@AndroidEntryPoint
class SnapshotJob : JobService() {
    @Inject lateinit var snapshots: SnapshotManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var task: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        task = scope.launch {
            val retry = withContext(Dispatchers.IO) {
                try {
                    if (snapshots.snapshotConfig.value.autoBackupEnabled) snapshots.createSnapshot()
                    false
                } catch (error: Exception) {
                    android.util.Log.e("SnapshotJob", "Scheduled backup failed", error)
                    true
                }
            }
            jobFinished(params, retry)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        task?.cancel()
        return true
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ID = 0x4842

        fun configure(context: Context, config: SnapshotConfig) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            if (!config.autoBackupEnabled) {
                scheduler.cancel(ID)
                return
            }
            val hours = when (config.frequency) {
                BackupFrequency.HOURLY -> 1L
                BackupFrequency.DAILY -> 24L
                BackupFrequency.WEEKLY -> 168L
            }
            val job = JobInfo.Builder(ID, ComponentName(context, SnapshotJob::class.java))
                .setPeriodic(hours * 3600000L).setPersisted(true).build()
            check(scheduler.schedule(job) == JobScheduler.RESULT_SUCCESS) { "Android declined the backup schedule" }
        }
    }
}
