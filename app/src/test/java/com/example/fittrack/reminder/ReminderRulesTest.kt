package com.example.fittrack.reminder

import com.example.fittrack.data.model.CompletedSet
import com.example.fittrack.data.model.PlannedExercise
import com.example.fittrack.data.model.ReminderSettings
import com.example.fittrack.data.model.WorkoutPlan
import com.example.fittrack.data.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReminderRulesTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val hour = 60 * 60 * 1000L

    // Monday, 30 November 2026.
    private fun at(day: Int, hourOfDay: Int, minute: Int = 0): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.NOVEMBER, day, hourOfDay, minute, 0)
        }.timeInMillis

    private val legs = PlannedExercise("squat", targetSets = 3, targetReps = 8, targetWeightKg = 60.0)
    private val mondayPlan = WorkoutPlan("legs", "Leg Day", dayOfWeek = 1, exercises = listOf(legs))

    private fun finishedAt(time: Long, planId: String = "legs") = WorkoutSession(
        id = "s-$time", planId = planId, startedAt = time - hour, finishedAt = time,
        completedSets = listOf(CompletedSet("squat", 1, 60.0, 8))
    )

    @Test
    fun delayPointsToLaterTimeToday() {
        assertEquals(8 * hour, ReminderRules.delayUntilNext(at(30, 10), 18, 0, utc))
    }

    @Test
    fun delayMovesToTomorrowWhenTimeHasPassed() {
        assertEquals(23 * hour, ReminderRules.delayUntilNext(at(30, 19), 18, 0, utc))
    }

    @Test
    fun delayAtExactReminderTimeWaitsAFullDay() {
        assertEquals(24 * hour, ReminderRules.delayUntilNext(at(30, 18), 18, 0, utc))
    }

    @Test
    fun delayKeepsMinutes() {
        assertEquals(30 * 60 * 1000L, ReminderRules.delayUntilNext(at(30, 7, 15), 7, 45, utc))
    }

    @Test
    fun trainingDayStartsOnMondayAndEndsOnSunday() {
        assertEquals(1, ReminderRules.trainingDay(at(30, 12), utc))
        assertEquals(2, ReminderRules.trainingDay(at(31, 12), utc)) // Calendar rolls into 1 December.
        assertEquals(7, ReminderRules.trainingDay(at(36, 12), utc)) // Sunday, 6 December.
    }

    @Test
    fun startOfDayIsMidnight() {
        assertEquals(at(30, 0), ReminderRules.startOfDay(at(30, 21, 40), utc))
    }

    @Test
    fun unfinishedPlanForTodayIsPending() {
        val pending = ReminderRules.pendingPlans(listOf(mondayPlan), emptyList(), 1, at(30, 0))
        assertEquals(listOf("legs"), pending.map { it.id })
    }

    @Test
    fun planFinishedTodayIsNotPending() {
        val sessions = listOf(finishedAt(at(30, 9)))
        assertTrue(ReminderRules.pendingPlans(listOf(mondayPlan), sessions, 1, at(30, 0)).isEmpty())
    }

    @Test
    fun workoutFromLastWeekDoesNotCountForToday() {
        val sessions = listOf(finishedAt(at(23, 9)))
        assertEquals(1, ReminderRules.pendingPlans(listOf(mondayPlan), sessions, 1, at(30, 0)).size)
    }

    @Test
    fun restDaysAndEmptyPlansAreSkipped() {
        val emptyMonday = WorkoutPlan("empty", "Empty", dayOfWeek = 1)
        assertTrue(ReminderRules.pendingPlans(listOf(mondayPlan), emptyList(), 2, at(31, 0)).isEmpty())
        assertTrue(ReminderRules.pendingPlans(listOf(emptyMonday), emptyList(), 1, at(30, 0)).isEmpty())
    }

    @Test
    fun anotherPlanFinishedTodayDoesNotHideThisPlan() {
        val sessions = listOf(finishedAt(at(30, 9), planId = "push"))
        assertEquals(1, ReminderRules.pendingPlans(listOf(mondayPlan), sessions, 1, at(30, 0)).size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun reminderSettingsRejectInvalidHour() {
        ReminderSettings(enabled = true, hour = 24, minute = 0)
    }
}
