package dev.keel.foundation.designsystem.component

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.foundation.common.MotionPreference
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KeelSpinnerUiTest {
    @Test
    fun itEndsOnAFullTurnAndNeverStopsShort() {
        assertEquals(360f, settleAngle(100f))
        assertEquals(360f, settleAngle(270f))
        // Within a quarter of the end it cannot brake in time: it makes one more turn.
        assertEquals(720f, settleAngle(300f))
        assertEquals(360f, settleAngle(0f))
        // Braking takes longer than spinning the same at normal speed.
        assertTrue(settleMillis(180f) > 450)
    }

    @Test
    fun aButtonKeepsSpinningUntilTheTurnClosesAndThenShowsItsTextAgain() = runComposeUiTest {
        var loading by mutableStateOf(true)
        mainClock.autoAdvance = false
        setContent { KeelTheme { KeelButton(ButtonModel("Save", loading = loading), onClick = {}) } }
        mainClock.advanceTimeBy(400)
        onNodeWithTag(SPINNER_TAG, useUnmergedTree = true).assertExists()
        onNodeWithText("Save", useUnmergedTree = true).assertDoesNotExist()

        loading = false
        mainClock.advanceTimeBy(100)
        // The load already finished, but the spin has not closed its turn yet.
        onNodeWithTag(SPINNER_TAG, useUnmergedTree = true).assertExists()

        mainClock.advanceTimeBy(3_000)
        onNodeWithTag(SPINNER_TAG, useUnmergedTree = true).assertDoesNotExist()
        onNodeWithText("Save", useUnmergedTree = true).assertExists()
    }

    @Test
    fun withoutMotionItLeavesAtOnce() = runComposeUiTest {
        var loading by mutableStateOf(true)
        mainClock.autoAdvance = false
        setContent { KeelTheme(motion = MotionPreference.Off) { if (rememberSpinner(loading).visible) Text("spinning") else Text("done") } }
        mainClock.advanceTimeBy(200)
        onNodeWithText("spinning").assertExists()
        loading = false
        mainClock.advanceTimeBy(50)
        onNodeWithText("done").assertExists()
    }
}
