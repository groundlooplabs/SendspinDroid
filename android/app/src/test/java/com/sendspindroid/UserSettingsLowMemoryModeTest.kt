package com.sendspindroid

import android.app.ActivityManager
import android.content.Context
import androidx.preference.PreferenceManager
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Low Memory Mode, which hides the artwork, is only ever on by the user's choice. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UserSettingsLowMemoryModeTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        UserSettings.resetForTesting()
        val activityManager = context.getSystemService(ActivityManager::class.java)
        shadowOf(activityManager).setIsLowRamDevice(true)
        assertTrue(activityManager.isLowRamDevice)
        UserSettings.initialize(context)
    }

    @After
    fun tearDown() {
        UserSettings.resetForTesting()
    }

    @Test
    fun `a device with little memory starts with it off`() {
        assertFalse(UserSettings.lowMemoryMode)
    }

    @Test
    fun `the user can turn it on`() {
        PreferenceManager.getDefaultSharedPreferences(context).edit()
            .putBoolean(UserSettings.KEY_LOW_MEMORY_MODE, true).commit()

        assertTrue(UserSettings.lowMemoryMode)
    }
}
