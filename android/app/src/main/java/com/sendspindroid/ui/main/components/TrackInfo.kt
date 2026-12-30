package com.sendspindroid.ui.main.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sendspindroid.R
import com.sendspindroid.ui.main.TrackMetadata
import com.sendspindroid.ui.main.buildMetadataString

/**
 * What is playing: the title, the artist, and the album with its year, each on
 * a line of its own, then the album artist where there is room for one. A new
 * track fades in over the last. [oneLine] puts the artist and the album on the
 * same line, for a window too short for two.
 */
@Composable
fun TrackInfo(
    metadata: TrackMetadata,
    albumArtist: String?,
    titleStyle: TextStyle,
    artistStyle: TextStyle,
    detailStyle: TextStyle,
    modifier: Modifier = Modifier,
    oneLine: Boolean = false,
) {
    AnimatedContent(
        targetState = metadata to albumArtist,
        transitionSpec = {
            (fadeIn(tween(350, delayMillis = 100)) + slideInVertically(tween(350, delayMillis = 100)) { it / 8 })
                .togetherWith(fadeOut(tween(150)))
                .using(SizeTransform(clip = false))
        },
        label = "trackInfo",
        modifier = modifier.fillMaxWidth(),
    ) { (track, trackAlbumArtist) ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = track.title.ifEmpty { stringResource(R.string.not_playing) },
                style = titleStyle,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (track.artist.isNotEmpty() && !oneLine) {
                Text(
                    text = track.artist,
                    style = artistStyle,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val album = buildMetadataString(if (oneLine) track.artist else "", track.album, track.year)
            if (album.isNotEmpty()) {
                Text(
                    text = album,
                    style = detailStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (trackAlbumArtist != null) {
                Text(
                    text = stringResource(R.string.album_artist_label, trackAlbumArtist),
                    style = detailStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The group being played to, as a pill. Nothing without one. */
@Composable
fun GroupPill(groupName: String, style: TextStyle, modifier: Modifier = Modifier) {
    if (groupName.isEmpty()) return
    val label = stringResource(R.string.group_label, groupName)
    Row(
        modifier = modifier
            // Said in full: the icon is what says "group" to the eye
            .clearAndSetSemantics { text = AnnotatedString(label) }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_speaker_group),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = groupName,
            style = style,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
