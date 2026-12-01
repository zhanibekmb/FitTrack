package com.example.fittrack.reminder

import com.example.fittrack.data.model.WorkoutPlan
import com.example.fittrack.data.model.WorkoutSession
import java.util.Calendar
import java.util.TimeZone

/** Pure reminder rules, kept free of Android classes so they can be unit-tested. */
object ReminderRules {

    /** Milliseconds from [nowMillis] until the next [hour]:[minute]; today if still ahead, otherwise tomorrow. */
    fun delayUntilNext(
        nowMillis: Long,
        hour: Int,
        minute: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val now = calendar(nowMillis, timeZone)
        val next = calendar(nowMillis, timeZone).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (!next.after(now)) next.add(Calendar.DAY_OF_YEAR, 1)
        return next.timeInMillis - nowMillis
    }

    /** Training day used by plans: Monday = 1 … Sunday = 7. */
    fun trainingDay(nowMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): Int {
        val day = calendar(nowMillis, timeZone).get(Calendar.DAY_OF_WEEK)
        return if (day == Calendar.SUNDAY) 7 else day - 1
    }

    fun startOfDay(nowMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): Long =
        calendar(nowMillis, timeZone).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    /**
     * Plans scheduled for [today] that have exercises and were not finished since [dayStartMillis].
     * An empty result means there is nothing to remind about.
     */
    fun pendingPlans(
        plans: List<WorkoutPlan>,
        sessions: List<WorkoutSession>,
        today: Int,
        dayStartMillis: Long
    ): List<WorkoutPlan> = plans.filter { plan ->
        plan.dayOfWeek == today && plan.exercises.isNotEmpty() && sessions.none { session ->
            session.planId == plan.id && (session.finishedAt ?: 0L) >= dayStartMillis
        }
    }

    private fun calendar(millis: Long, timeZone: TimeZone): Calendar =
        Calendar.getInstance(timeZone).apply { timeInMillis = millis }
}
