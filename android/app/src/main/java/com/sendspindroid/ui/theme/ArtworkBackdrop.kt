package com.sendspindroid.ui.theme

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.sendspindroid.ui.main.ArtworkSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * The cover, blurred out of recognition, as the background of Now Playing.
 * Nothing is drawn without a cover, or before it has loaded; the last one
 * stays until the next is ready, and then fades into it.
 *
 * Text on it keeps 4.5:1. No point of it is lighter in dark mode, or darker in
 * light mode, than the text colors of [colors] allow ([backdropLimit]).
 *
 * It is blurred in software at [BackdropSize] pixels and scaled up, which
 * takes no time worth measuring and looks the same on every Android version:
 * the platform's own blur starts at Android 12, which many TVs do not have.
 *
 * @param colors The colors of what is on it: the ones being blended to, not
 *   those of a blend's every frame.
 */
@Composable
fun ArtworkBackdrop(source: ArtworkSource?, colors: ColorScheme, dark: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val blurred by produceState<BlurredArt?>(null, source) {
        value = source?.let {
            val request = ImageRequest.Builder(context)
                .data(it.model)
                .size(BackdropSize)
                .allowHardware(false)
                .build()
            val loaded = (context.imageLoader.execute(request) as? SuccessResult)?.drawable as? BitmapDrawable
            loaded?.let { withContext(Dispatchers.Default) { blur(it.bitmap) } }
        }
    }
    val limit = backdropLimit(colors, dark)
    val image = remember(blurred, limit, dark) { blurred?.withinLimit(limit, dark)?.asImageBitmap() }
    Crossfade(targetState = image, animationSpec = tween(BlendMillis), label = "backdrop", modifier = modifier) {
        if (it != null) {
            Image(
                bitmap = it,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
            )
        }
    }
}

/** What Coil loads for this source. */
internal val ArtworkSource.model: Any
    get() = when (this) {
        is ArtworkSource.ByteArray -> data
        is ArtworkSource.Uri -> uri
        is ArtworkSource.Url -> url
    }

/** A small square of linear-light RGB, three floats a pixel. */
internal class BlurredArt(val size: Int, val rgb: FloatArray)

private const val BackdropSize = 48
private const val BlurRadius = 5
private const val BlurPasses = 3

/** The contrast text is to keep, with a little over for rounding to 8 bits. */
private const val BackdropContrast = 4.7f

/**
 * The luminance the backdrop may reach: the most in dark mode, the least in
 * light mode, that leaves [BackdropContrast] to every color Now Playing writes
 * in.
 */
internal fun backdropLimit(colors: ColorScheme, dark: Boolean): Float {
    val text = listOf(colors.onBackground, colors.onSurface, colors.onSurfaceVariant, colors.primary)
        .map { it.luminance() }
    return if (dark) {
        ((text.min() + 0.05f) / BackdropContrast - 0.05f).coerceAtLeast(0f)
    } else {
        ((text.max() + 0.05f) * BackdropContrast - 0.05f).coerceAtMost(1f)
    }
}

/** Box-blurs [bitmap], shrunk to a [BackdropSize] square, [BlurPasses] times each way. */
internal fun blur(bitmap: Bitmap): BlurredArt {
    val n = BackdropSize
    val pixels = IntArray(n * n)
    val small = Bitmap.createScaledBitmap(bitmap, n, n, true)
    small.getPixels(pixels, 0, n, 0, 0, n, n)
    var from = FloatArray(n * n * 3) { linear(pixels[it / 3] shr (16 - 8 * (it % 3)) and 0xFF) }
    var to = FloatArray(from.size)
    repeat(BlurPasses) {
        for (step in intArrayOf(1, n)) {
            val line = if (step == 1) n else 1
            for (row in 0 until n) for (column in 0 until n) for (channel in 0 until 3) {
                var sum = 0f
                for (offset in -BlurRadius..BlurRadius) {
                    sum += from[(row * line + (column + offset).coerceIn(0, n - 1) * step) * 3 + channel]
                }
                to[(row * line + column * step) * 3 + channel] = sum / (2 * BlurRadius + 1)
            }
            from = to.also { to = from }
        }
    }
    return BlurredArt(n, from)
}

/**
 * This as a bitmap that is nowhere past [limit]. The whole picture is dimmed,
 * or in light mode lightened, by the same amount, so what is light and dark in
 * it still shows.
 */
internal fun BlurredArt.withinLimit(limit: Float, dark: Boolean): Bitmap {
    val luminances = List(size * size) {
        0.2126f * rgb[it * 3] + 0.7152f * rgb[it * 3 + 1] + 0.0722f * rgb[it * 3 + 2]
    }
    val scale: Float
    val lift: Float
    if (dark) {
        scale = (limit / luminances.max().coerceAtLeast(1e-6f)).coerceAtMost(1f)
        lift = 0f
    } else {
        val least = luminances.min()
        lift = if (least >= limit) 0f else (limit - least) / (1f - least)
        scale = 1f - lift
    }
    val pixels = IntArray(size * size) {
        fun channel(c: Int) = (gamma(rgb[it * 3 + c] * scale + lift) * 255).roundToInt().coerceIn(0, 255)
        (0xFF shl 24) or (channel(0) shl 16) or (channel(1) shl 8) or channel(2)
    }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}

private fun linear(value: Int): Float {
    val s = value / 255f
    return if (s <= 0.04045f) s / 12.92f else ((s + 0.055f) / 1.055f).pow(2.4f)
}

private fun gamma(value: Float): Float =
    if (value <= 0.0031308f) value * 12.92f else 1.055f * value.pow(1 / 2.4f) - 0.055f
