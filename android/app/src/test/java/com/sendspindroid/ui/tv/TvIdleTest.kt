package com.sendspindroid.ui.tv

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.sendspindroid.ui.theme.SendSpinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The controls go once the remote is left alone, and the press that brings them back does nothing else. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land")
class TvIdleTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val state = TvIdleState()
    private var playing by mutableStateOf(true)
    private var plays = 0

    private fun show() {
        composeTestRule.setContent {
            SendSpinTheme {
                TvIdleFrame(state) {
                    AllowTvIdle(playing)
                    Row {
                        Button(onClick = { plays++ }) { Text("Play") }
                        Button(onClick = {}) { Text("Next") }
                    }
                }
            }
        }
        composeTestRule.onNodeWithText("Play").requestFocus()
        composeTestRule.waitForIdle()
    }

    private fun leaveAlone(ms: Long = IdleAfterMs + 1_000) {
        composeTestRule.mainClock.advanceTimeBy(ms)
        composeTestRule.waitForIdle()
    }

    private fun press(key: Key) {
        composeTestRule.onNodeWithText("Play").performKeyInput { pressKey(key) }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `OK while idle brings the controls back without pressing one`() {
        show()
        leaveAlone()
        assertTrue(state.idle)

        press(Key.DirectionCenter)
        assertFalse(state.idle)
        assertEquals(0, plays)

        press(Key.DirectionCenter)
        assertEquals(1, plays)
    }

    @Test
    fun `an arrow while idle leaves focus where it was, and the next one moves it`() {
        show()
        leaveAlone()

        press(Key.DirectionRight)
        assertFalse(state.idle)
        composeTestRule.onNodeWithText("Play").assertIsFocused()

        press(Key.DirectionRight)
        composeTestRule.onNodeWithText("Next").assertIsFocused()
    }

    @Test
    fun `a press starts the wait again`() {
        show()
        leaveAlone(IdleAfterMs - 2_000)
        press(Key.DirectionUp)
        leaveAlone(IdleAfterMs - 2_000)
        assertFalse(state.idle)
        leaveAlone()
        assertTrue(state.idle)
    }

    @Test
    fun `back while idle brings the controls back`() {
        show()
        leaveAlone()
        composeTestRule.runOnUiThread { composeTestRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
        assertFalse(state.idle)
        assertFalse(composeTestRule.activity.isFinishing)
    }

    @Test
    fun `nothing playing keeps the controls, and pausing brings them back`() {
        playing = false
        show()
        leaveAlone()
        assertFalse(state.idle)

        playing = true
        composeTestRule.waitForIdle()
        leaveAlone()
        assertTrue(state.idle)
        playing = false
        composeTestRule.waitForIdle()
        assertFalse(state.idle)
    }
}
