package io.github.rickybrent.minimal_symlayer_keyboard

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** The daily check for a newer version, run by Android when there is a connection. */
class UpdateJobService : JobService() {
	override fun onStartJob(params: JobParameters): Boolean {
		if (!Updates.isEnabled(this)) return false
		thread {
			try {
				val updater = Updater(this)
				if (updater.check() is Updater.Result.Ready) updater.install(userAsked = false)
				Updates.changed()
			} finally {
				jobFinished(params, false)
			}
		}
		return true
	}

	// The next day's run makes up for one that was cut short.
	override fun onStopJob(params: JobParameters) = false

	companion object {
		private const val JOB_ID = 1

		/** @return Whether the check is set up. */
		fun schedule(context: Context): Boolean {
			val scheduler = context.getSystemService(JobScheduler::class.java) ?: return false
			if (scheduler.getPendingJob(JOB_ID) != null) return true
			val job = JobInfo.Builder(JOB_ID, ComponentName(context, UpdateJobService::class.java))
				.setRequiredNetworkType(JobInfo.NETWORK_TYPE_NOT_ROAMING)
				.setPeriodic(TimeUnit.DAYS.toMillis(1))
				.build()
			return scheduler.schedule(job) == JobScheduler.RESULT_SUCCESS
		}
	}
}
