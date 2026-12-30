package com.sendspindroid.ui.main.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * The thumb of Now Playing's sliders: a dot, centred in the height of
 * Material's own thumb so that the slider is as easy to grab.
 */
@Composable
internal fun SlimSliderThumb(color: Color) {
    Box(Modifier.height(44.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(16.dp).background(color, CircleShape))
    }
}

/** The track of Now Playing's sliders: a thin unbroken line. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SlimSliderTrack(state: SliderState, color: Color) {
    SliderDefaults.Track(
        sliderState = state,
        modifier = Modifier.height(5.dp),
        colors = SliderDefaults.colors(
            activeTrackColor = color,
            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        drawStopIndicator = null,
        drawTick = { _, _ -> },
        thumbTrackGapSize = 0.dp,
    )
}
