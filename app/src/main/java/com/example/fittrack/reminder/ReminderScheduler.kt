package com.example.fittrack.reminder

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.fittrack.data.model.ReminderSettings
import java.util.concurrent.TimeUnit

/** Turns reminder settings into WorkManager jobs. WorkManager keeps them after app close and reboot. */
object ReminderScheduler {
    const val DAILY_WORK_NAME = "workout_daily_reminder"
    const val TEST_WORK_NAME = "workout_test_reminder"

    /** Schedules the daily reminder at the chosen time, or cancels it when reminders are off. */
    fun apply(context: Context, settings: ReminderSettings, nowMillis: Long = System.currentTimeMillis()) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!settings.enabled) {
            workManager.cancelUniqueWork(DAILY_WORK_NAME)
            return
        }
        val firstRunDelay = ReminderRules.delayUntilNext(nowMillis, settings.hour, settings.minute)
        val request = PeriodicWorkRequestBuilder<WorkoutReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(firstRunDelay, TimeUnit.MILLISECONDS)
            .build()
        // Replace the old job so a new time takes effect from the next occurrence.
        workManager.enqueueUniquePeriodicWork(
            DAILY_WORK_NAME,
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            request
        )
    }

    /** Runs the reminder once right now, for checking notifications and the project demo. */
    fun sendTest(context: Context) {
        val request = OneTimeWorkRequestBuilder<WorkoutReminderWorker>()
            .setInputData(workDataOf(WorkoutReminderWorker.KEY_TEST to true))
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(TEST_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }
}
