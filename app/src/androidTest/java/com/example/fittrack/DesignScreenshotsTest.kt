package com.example.fittrack

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.fittrack.data.repository.FitTrackContainer
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.Calendar

/** Captures the real app with temporary workout records, then removes those records. */
class DesignScreenshotsTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before fun awaitStorage() {
        compose.waitUntil(15_000) { !FitTrackContainer.repository.data.value.isLoading }
    }

    @Test fun captureLightAndDarkScreens() {
        val repository = FitTrackContainer.repository
        val plan = repository.data.value.plans.first { it.id == "push-day" }
        val createdSessions = mutableListOf<String>()
        val day = Calendar.getInstance().get(Calendar.DAY_OF_WEEK).let { if (it == Calendar.SUNDAY) 7 else it - 1 }
        runBlocking {
            repository.discardWorkout()
            repository.editPlan(plan.id, plan.name, day)
            listOf(15.0, 17.5, 20.0).forEach { weight ->
                repository.startWorkout(plan.id)
                for (set in 1..3) repository.completeSet("db-bench", set, weight, 12)
                repository.finishWorkout()?.let { createdSessions += it.id }
            }
        }
        try {
            selectTheme("Light theme")
            tab("home"); capture("home-light")
            tab("plans"); capture("plans-light")
            compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Push Day"))
            compose.onNodeWithText("Push Day").performClick()
            capture("plan-light")
            compose.onNodeWithText("Start Workout").performScrollTo().performClick()
            capture("workout-light")
            compose.onNodeWithContentDescription("Back").performClick()
            compose.onNodeWithContentDescription("Back").performClick()
            tab("history"); capture("history-light")
            selectTheme("Dark theme"); capture("settings-dark")
            tab("home"); capture("home-dark")
            tab("plans"); capture("plans-dark")
            tab("history"); capture("history-dark")
        } finally {
            repository.discardWorkout()
            runBlocking {
                repository.editPlan(plan.id, plan.name, plan.dayOfWeek)
                val dao = FitTrackContainer.database(compose.activity).historyDao()
                createdSessions.forEach { dao.deleteSessionById(it) }
            }
            selectTheme("System default")
        }
    }

    private fun tab(name: String) { compose.onNodeWithTag("tab_$name").performClick(); compose.waitForIdle() }
    private fun selectTheme(label: String) {
        tab("settings")
        compose.onNodeWithText(label).performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(hasText(label) and isSelected()).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(label).assertIsSelected()
        compose.waitForIdle()
    }
    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        android.os.SystemClock.sleep(300)
        val directory = File(compose.activity.getExternalFilesDir(null), "screenshots").apply { mkdirs() }
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
