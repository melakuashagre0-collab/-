package com.example.notification

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.util.Log
import com.example.data.local.SchoolDatabase
import com.example.data.remote.SupabaseSyncService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Lightweight native JobService (API 21+) that periodically syncs with Supabase
 * in the background even when the student closes the app, triggering real
 * Android push notifications for new Announcements, PDF Books, Useful Links, and Rules.
 */
class SchoolSyncJobService : JobService() {

    private var syncJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        syncJob = CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = SchoolDatabase.getInstance(applicationContext)
                db.populateInitialData(applicationContext)
                val dao = db.schoolDao()
                SupabaseSyncService.syncWithRemote(
                    dao = dao,
                    context = applicationContext,
                    syncStudents = false
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Background sync skipped: ${e.message}")
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        syncJob?.cancel()
        return true
    }

    companion object {
        private const val TAG = "SchoolSyncJobService"
        private const val JOB_ID = 4091

        fun schedulePeriodicSync(context: Context) {
            try {
                val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
                if (scheduler.getPendingJob(JOB_ID) != null) return
                val componentName = ComponentName(context, SchoolSyncJobService::class.java)
                val jobInfo = JobInfo.Builder(JOB_ID, componentName)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(15 * 60 * 1000L) // Every 15 minutes (Android system minimum)
                    .setPersisted(true)
                    .build()
                scheduler.schedule(jobInfo)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to schedule background sync job", e)
            }
        }
    }
}
