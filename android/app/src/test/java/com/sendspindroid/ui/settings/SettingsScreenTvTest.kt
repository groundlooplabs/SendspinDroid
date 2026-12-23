package com.sendspindroid.ui.settings

import android.app.Application
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.test.core.app.ApplicationProvider
import com.sendspindroid.ui.adaptive.FormFactor
import com.sendspindroid.ui.adaptive.LocalFormFactor
import com.sendspindroid.ui.theme.SendSpinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Settings driven by a remote: moving between the categories and their
 * settings, that Down from the Theme row reaches Album colors, and which
 * controls are focus stops at all.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp")
class SettingsScreenTvTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val viewModel = SettingsViewModel(ApplicationProvider.getApplicationContext<Application>())

    private val radioButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

    // Not hasSetTextAction(): on a TV the field is read-only until OK, which leaves out SetText.
    private val textField = SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText)

    private lateinit var backDispatcher: OnBackPressedDispatcher

    /** Input sessions started by the screen's text fields: each one opens the keyboard. */
    private var keyboardsOpened = 0

    private fun show(formFactor: FormFactor, canShare: Boolean = true) {
        composeTestRule.setContent {
            backDispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            InterceptPlatformTextInput(
                interceptor = { request, nextHandler ->
                    keyboardsOpened++
                    nextHandler.startInputMethod(request)
                }
            ) {
                CompositionLocalProvider(LocalFormFactor provides formFactor) {
                    SendSpinTheme {
                        SettingsScreen(
                            viewModel = viewModel,
                            onNavigateBack = {},
                            onExportLogs = {},
                            onReportProblem = {},
                            onRestartApp = {},
                            canShare = canShare
                        )
                    }
                }
            }
        }
    }

    /** Opens a category from the list at the left, as OK on it does. */
    private fun open(category: String) {
        composeTestRule.onNodeWithText(category).performClick()
        composeTestRule.waitForIdle()
    }

    private fun press(key: Key) {
        composeTestRule.onRoot().performKeyInput { pressKey(key) }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `on a TV focus starts on the first category, with its settings beside it`() {
        show(FormFactor.TV)

        composeTestRule.onNodeWithText("Player").assertIsFocused()
        composeTestRule.onNodeWithText("Player Name").assertExists()
        composeTestRule.onAllNodesWithText("Album colors").assertCountEquals(0)
        composeTestRule.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Back"))
        ).assertCountEquals(0)
    }

    @Test
    fun `on a TV moving down the categories shows each one's settings`() {
        show(FormFactor.TV)

        press(Key.DirectionDown)
        press(Key.DirectionDown)

        composeTestRule.onNodeWithText("Display").assertIsFocused()
        composeTestRule.onNodeWithText("Album colors").assertExists()
        composeTestRule.onAllNodesWithText("Player Name").assertCountEquals(0)
    }

    @Test
    fun `on a TV Right enters a category's settings, and Left returns to that category`() {
        show(FormFactor.TV)
        press(Key.DirectionDown)
        press(Key.DirectionDown)

        press(Key.DirectionRight)
        composeTestRule.onNodeWithText("Keep Screen On").assertIsFocused()

        press(Key.DirectionLeft)
        composeTestRule.onNodeWithText("Display").assertIsFocused()
        composeTestRule.onNodeWithText("Album colors").assertExists()
    }

    @Test
    fun `on a TV Back returns to the category from a row that uses Left itself`() {
        show(FormFactor.TV)
        open("Audio Sync")
        composeTestRule.onNodeWithText("Manual Sync Offset").assertIsFocused()

        composeTestRule.runOnUiThread { backDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Audio Sync").assertIsFocused()
    }

    @Test
    fun `a switch is one control, the row with its label`() {
        show(FormFactor.TV)
        open("Display")

        composeTestRule.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertCountEquals(2)
        val before = viewModel.keepScreenOn.value
        composeTestRule.onNodeWithText("Keep Screen On").performClick()
        composeTestRule.waitForIdle()
        assertEquals(!before, viewModel.keepScreenOn.value)
    }

    @Test
    fun `on a TV Down from the Theme row reaches Album colors`() {
        show(FormFactor.TV)
        open("Display")
        // The rightmost segment: the one Down used to carry past the - value + buttons.
        val dark = composeTestRule.onNodeWithText("Dark")
        dark.requestFocus()

        dark.performKeyInput { pressKey(Key.DirectionDown) }
        val albumColors = composeTestRule.onNodeWithText("Album colors")
        albumColors.assertIsFocused()
    }

    @Test
    fun `on a TV Left and Right on the sync offset row step the offset`() {
        show(FormFactor.TV)
        open("Audio Sync")
        val row = composeTestRule.onNodeWithText("Manual Sync Offset")
        row.performScrollTo().requestFocus()
        val before = viewModel.syncOffset.value

        row.performKeyInput { pressKey(Key.DirectionRight) }
        composeTestRule.waitForIdle()
        assertEquals(before + 10, viewModel.syncOffset.value)

        row.performKeyInput { pressKey(Key.DirectionLeft) }
        row.performKeyInput { pressKey(Key.DirectionLeft) }
        composeTestRule.waitForIdle()
        assertEquals(before - 10, viewModel.syncOffset.value)
        // Left and Right adjust; they do not move focus off the row.
        row.assertIsFocused()
    }

    @Test
    @Config(qualifiers = DIALOG_TEXT_FIELD_SCREEN)
    fun `on a TV OK on the sync offset row opens the dialog on its text field`() {
        show(FormFactor.TV)
        open("Audio Sync")
        val row = composeTestRule.onNodeWithText("Manual Sync Offset")
        row.performScrollTo().requestFocus()

        row.performKeyInput { pressKey(Key.DirectionCenter) }

        composeTestRule.onNodeWithText("Sync Offset (ms)").assertExists()
        composeTestRule.onNode(textField).assertIsFocused()
        assertEquals(0, keyboardsOpened)
    }

    // A SelectionContainer is a focus stop with no focus semantics of its
    // own, so these move focus with the D-pad to find it.

    @Test
    fun `on a TV the pairing token and client id are not focus stops`() {
        show(FormFactor.TV)
        // On the QR code, then Down past the token and the client id.
        open("Pairing")
        press(Key.DirectionDown)

        composeTestRule.onNodeWithText("Dynamic pairing code").assertIsFocused()
        composeTestRule.onAllNodesWithText("Copy pairing token").assertCountEquals(0)
        composeTestRule.onNodeWithText("Scan with your phone", substring = true).assertExists()
    }

    @Test
    fun `on a phone the pairing token can still be selected and copied`() {
        show(FormFactor.PHONE)
        composeTestRule.onNodeWithText("Player Name").requestFocus()

        // The token's SelectionContainer takes focus, and shows in no node.
        composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        composeTestRule.onAllNodes(isFocused()).assertCountEquals(0)

        composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        composeTestRule.onNodeWithText("Copy pairing token").assertIsFocused()
    }

    @Test
    fun `on a TV the Head Unit layout and Full Screen Mode are not offered`() {
        show(FormFactor.TV)
        open("Display")

        composeTestRule.onAllNodesWithText("Layout Mode").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Full Screen Mode").assertCountEquals(0)
    }

    @Test
    fun `without a share target Report a problem and Export Debug Logs are hidden`() {
        show(FormFactor.TV, canShare = false)
        open("Diagnostics & Feedback")

        composeTestRule.onAllNodesWithText("Report a problem").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Export Debug Logs").assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = DIALOG_TEXT_FIELD_SCREEN)
    fun `on a TV the player name dialog opens on its text field`() {
        show(FormFactor.TV)
        open("Player")
        composeTestRule.onNodeWithText("Player Name")
            .performKeyInput { pressKey(Key.DirectionCenter) }

        composeTestRule.onNode(textField).assertIsFocused()
    }

    @Test
    @Config(qualifiers = DIALOG_TEXT_FIELD_SCREEN)
    fun `on a TV the dialog's text field opens the keyboard on OK, not on focus`() {
        show(FormFactor.TV)
        open("Player")
        composeTestRule.onNodeWithText("Player Name")
            .performKeyInput { pressKey(Key.DirectionCenter) }
        val field = composeTestRule.onNode(textField)
        field.assertIsFocused()
        // The keyboard would cover the dialog's OK and Cancel.
        assertEquals(0, keyboardsOpened)

        field.performKeyInput { pressKey(Key.DirectionCenter) }
        composeTestRule.waitForIdle()

        assertTrue(keyboardsOpened > 0)
        field.assertIsFocused()
    }

    @Test
    @Config(qualifiers = DIALOG_TEXT_FIELD_SCREEN)
    fun `on a phone the dialog's text field opens the keyboard when it takes focus`() {
        show(FormFactor.PHONE)
        composeTestRule.onNodeWithText("Player Name").performClick()

        composeTestRule.onNode(textField).performClick()
        composeTestRule.waitForIdle()

        assertTrue(keyboardsOpened > 0)
    }

    @Test
    fun `on a TV the codec dialog opens on the selected codec`() {
        show(FormFactor.TV)
        open("Audio Sync")
        composeTestRule.onNodeWithText("Preferred Audio Codec").performScrollTo().performClick()

        // The selected codec, or the first one this device can play if it cannot play that.
        val supported = viewModel.supportedCodecs.value
        val expected = viewModel.preferredCodec.value.takeIf { it in supported } ?: supported.first()
        composeTestRule.onNode(radioButton and hasText(codecLabel(expected))).assertIsFocused()
    }

    @Test
    fun `each codec is one control, the row with its label`() {
        show(FormFactor.PHONE)
        composeTestRule.onNodeWithText("Preferred Audio Codec").performScrollTo().performClick()

        // A RadioButton with its own onClick would be a second radio node, without the label.
        composeTestRule.onAllNodes(radioButton and SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
            .assertCountEquals(0)
        listOf("Opus", "FLAC", "PCM").forEach { label ->
            composeTestRule.onAllNodes(radioButton and hasText(label)).assertCountEquals(1)
        }
    }

    private fun codecLabel(codec: String) = when (codec) {
        "opus" -> "Opus"
        "flac" -> "FLAC"
        else -> "PCM"
    }

    private companion object {
        /**
         * Robolectric's default screen. On a 960x540dp one, Compose under
         * Robolectric never goes idle once a text field in a dialog has focus,
         * a bare AlertDialog with an OutlinedTextField included.
         */
        const val DIALOG_TEXT_FIELD_SCREEN = "w320dp-h470dp"
    }
}
