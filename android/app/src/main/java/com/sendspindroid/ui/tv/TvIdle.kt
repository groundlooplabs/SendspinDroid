package com.sendspindroid.ui.tv

import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay

/**
 * Whether the remote has been left alone while music plays, so that only the
 * music is to be shown: the controls and the side menu's rail fade out.
 */
@Stable
class TvIdleState {
    /** The screen shown has something to look at without its controls. */
    var allowed by mutableStateOf(false)
        internal set
    var idle by mutableStateOf(false)
        private set
    private var presses by mutableIntStateOf(0)

    fun wake() {
        idle = false
        presses++
    }

    @Composable
    internal fun Track() {
        val context = LocalContext.current
        LaunchedEffect(allowed, presses) {
            idle = false
            if (!allowed) return@LaunchedEffect
            delay(IdleAfterMs)
            // A screen reader's user finds the controls by their being there
            val accessibility = context.getSystemService(AccessibilityManager::class.java)
            idle = accessibility?.isTouchExplorationEnabled != true
        }
        // Back from another screen
        LifecycleResumeEffect(Unit) {
            wake()
            onPauseOrDispose {}
        }
    }
}

/** The [TvIdleState] of the [TvIdleFrame] around this, if there is one. */
val LocalTvIdle = staticCompositionLocalOf<TvIdleState?> { null }

/**
 * Watches the remote for [state] around [content]. The press that ends the
 * idle state does only that: with the controls out of sight, the user cannot
 * mean one of them. The keys that need no control, such as Play/Pause and
 * the volume, act as well.
 */
@Composable
fun TvIdleFrame(state: TvIdleState, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    state.Track()
    // The key whose press ended the idle state, until it is let go
    var waking by remember { mutableStateOf<Key?>(null) }
    Box(
        modifier = modifier.onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyDown) {
                if (state.idle && event.key in ScreenKeys) waking = event.key
                state.wake()
                event.key == waking
            } else {
                (event.key == waking).also { if (it) waking = null }
            }
        }
    ) {
        CompositionLocalProvider(LocalTvIdle provides state) { content() }
        // Registered after the content's handlers, and so asked before them.
        // Back does not come as a key where the system handles it itself.
        BackHandler(enabled = state.idle) { state.wake() }
    }
}

/** Lets the frame around this go idle while [allowed]. */
@Composable
fun AllowTvIdle(allowed: Boolean) {
    val state = LocalTvIdle.current ?: return
    DisposableEffect(state, allowed) {
        state.allowed = allowed
        onDispose { state.allowed = false }
    }
}

/** 1 while the controls are to be seen, on its way to 0 while idle. */
@Composable
fun tvControlsAlpha(state: TvIdleState?): State<Float> {
    val idle = state?.idle == true
    return animateFloatAsState(
        targetValue = if (idle) 0f else 1f,
        animationSpec = tween(if (idle) 1200 else 250),
        label = "tvControls"
    )
}

/** The keys that act on what is on the screen. */
private val ScreenKeys = setOf(
    Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight,
    Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.Back, Key.Menu,
)

internal const val IdleAfterMs = 15_000L
