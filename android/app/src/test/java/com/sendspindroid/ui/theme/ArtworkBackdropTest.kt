package com.sendspindroid.ui.theme

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.sendspindroid.sendspin.protocol.ColorState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The blurred cover never takes the contrast away from the text on it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArtworkBackdropTest {

    /** Left half [left], right half [right]. */
    private fun cover(left: Int, right: Int): Bitmap =
        Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888).apply {
            for (x in 0 until 200) for (y in 0 until 200) setPixel(x, y, if (x < 100) left else right)
        }

    private val covers = listOf(
        cover(AndroidColor.WHITE, AndroidColor.WHITE),
        cover(AndroidColor.BLACK, AndroidColor.BLACK),
        cover(AndroidColor.BLACK, AndroidColor.WHITE),
        cover(AndroidColor.YELLOW, AndroidColor.BLUE),
        cover(AndroidColor.RED, AndroidColor.CYAN),
    )

    private fun assertReadable(colors: ColorScheme, dark: Boolean) = covers.forEach { cover ->
        val backdrop = blur(cover).withinLimit(backdropLimit(colors, dark), dark)
        val worst = (0 until backdrop.width).minOf { x ->
            (0 until backdrop.height).minOf { y ->
                val behind = Color(backdrop.getPixel(x, y))
                listOf(colors.onBackground, colors.onSurfaceVariant, colors.primary).minOf { contrast(it, behind) }
            }
        }
        assertTrue("contrast falls to $worst", worst >= 4.5)
    }

    private val material = darkColorScheme(
        primary = md_theme_dark_primary,
        onBackground = md_theme_dark_onBackground,
        onSurfaceVariant = md_theme_dark_onSurfaceVariant,
    )
    private val materialLight = lightColorScheme(
        primary = md_theme_light_primary,
        onBackground = md_theme_light_onBackground,
        onSurfaceVariant = md_theme_light_onSurfaceVariant,
    )

    /** `on_dark` at the 4.5:1 floor on black, the least a server may send. */
    private val palette = ColorState(
        timestamp = 1,
        backgroundDark = 0xFF000000.toInt(),
        backgroundLight = 0xFFE2A498.toInt(),
        onDark = 0xFF72747E.toInt(),
        onLight = 0xFF221E3E.toInt(),
    )

    @Test
    fun `text on any cover keeps 4_5 to 1 in the Material colors`() {
        assertReadable(material, dark = true)
        assertReadable(materialLight, dark = false)
    }

    @Test
    fun `text on any cover keeps 4_5 to 1 in the server's colors`() {
        assertReadable(material.withServerColors(palette, dark = true)!!, dark = true)
        assertReadable(materialLight.withServerColors(palette, dark = false)!!, dark = false)
    }

    @Test
    fun `a cover's halves still differ, and its edge between them is gone`() {
        val limit = backdropLimit(material, dark = true)
        val backdrop = blur(cover(AndroidColor.RED, AndroidColor.BLUE)).withinLimit(limit, dark = true)
        val left = Color(backdrop.getPixel(0, 20))
        val right = Color(backdrop.getPixel(backdrop.width - 1, 20))
        assertTrue("$left and $right", left.red > left.blue && right.blue > right.red)
        // No step of the way across is more than a sixth of the whole
        val reds = (0 until backdrop.width).map { Color(backdrop.getPixel(it, 20)).red }
        assertTrue(reds.zipWithNext().all { (a, b) -> a - b <= (reds.first() - reds.last()) / 6 })
    }

    @Test
    fun `a dark cover is not made any lighter`() {
        val backdrop = blur(cover(0xFF101010.toInt(), 0xFF101010.toInt()))
            .withinLimit(backdropLimit(material, dark = true), dark = true)
        assertEquals(0x10, AndroidColor.red(backdrop.getPixel(10, 10)))
    }
}
