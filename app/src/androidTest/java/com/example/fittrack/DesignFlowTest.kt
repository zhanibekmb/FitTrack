package com.example.fittrack

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso.closeSoftKeyboard
import com.example.fittrack.data.repository.FitTrackContainer
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class DesignFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before fun awaitStorage() {
        compose.waitUntil(15_000) { !FitTrackContainer.repository.data.value.isLoading }
    }

    @Test fun primaryDestinationsAndPlanSearchKeepTheirState() {
        listOf("home", "plans", "history", "settings").forEach { destination ->
            compose.onNodeWithTag("tab_$destination").assertHeightIsAtLeast(48.dp)
                .assertWidthIsAtLeast(48.dp).performClick().assertIsSelected()
        }
        compose.onNodeWithTag("tab_plans").performClick()
        compose.onNodeWithText("Export Plans").performScrollTo().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("Import Plans").performScrollTo().assertHeightIsAtLeast(48.dp)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextInput("Push")
        closeSoftKeyboard()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Push Day"))
        compose.onNodeWithText("Push Day").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("tab_history").performClick()
        compose.onNodeWithTag("tab_plans").performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasSetTextAction())
        compose.onNode(hasSetTextAction()).assertTextContains("Push")
        compose.onNodeWithTag("create_plan_fab").assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp).performClick()
        compose.onNodeWithContentDescription("Back").assertHeightIsAtLeast(48.dp).performClick()
        compose.onNodeWithTag("tab_plans").assertIsSelected()
    }

    @Test fun timerAndReminderActionsRemainReachable() {
        compose.onNodeWithTag("tab_settings").performClick()
        compose.onNodeWithText("Reminder time").performScrollTo().performClick()
        compose.onNodeWithText("Save").assertHeightIsAtLeast(48.dp).assertIsDisplayed()
        compose.onNodeWithText("Cancel").assertHeightIsAtLeast(48.dp).performClick()
        compose.onNodeWithTag("tab_plans").performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Push Day"))
        compose.onNodeWithText("Push Day").performClick()
        compose.onNodeWithText("Start Workout").performScrollTo().performClick()
        try {
            compose.onNodeWithText("Start / Resume").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
            compose.onNodeWithText("Pause").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
            compose.onNodeWithText("Skip rest").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
            compose.onNodeWithText("Reset").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
            compose.onNodeWithText("Custom rest (seconds)").performScrollTo().performClick()
            compose.onNodeWithText("Apply duration").performScrollTo().assertHeightIsAtLeast(48.dp).assertIsDisplayed()
        } finally {
            compose.runOnIdle { FitTrackContainer.repository.discardWorkout() }
        }
    }
}
