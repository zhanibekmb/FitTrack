package com.example.fittrack.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.fittrack.R
import com.example.fittrack.data.repository.FitTrackContainer
import com.example.fittrack.data.repository.WorkoutPlanRepository
import kotlinx.coroutines.CancellationException

/**
 * Background job run by WorkManager once a day (and once for the test button).
 * It reads plans and finished workouts from Room and reminds only about today's unfinished plans,
 * so the user is not disturbed on rest days or after the workout is already done.
 */
class WorkoutReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val isTest = inputData.getBoolean(KEY_TEST, false)
        return try {
            val stored = WorkoutPlanRepository(FitTrackContainer.database(applicationContext)).read()
            val now = System.currentTimeMillis()
            val pending = ReminderRules.pendingPlans(
                plans = stored.plans,
                sessions = stored.sessions,
                today = ReminderRules.trainingDay(now),
                dayStartMillis = ReminderRules.startOfDay(now)
            )
            when {
                pending.isNotEmpty() -> ReminderNotifier.show(
                    applicationContext,
                    applicationContext.getString(R.string.reminder_text, pending.joinToString { it.name })
                )
                isTest -> ReminderNotifier.show(
                    applicationContext,
                    applicationContext.getString(R.string.reminder_test_rest_day)
                )
            }
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // A locked or busy database is temporary: let WorkManager try again with backoff.
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val KEY_TEST = "is_test"
        private const val MAX_RETRIES = 3
    }
}
