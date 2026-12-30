package com.sendspindroid.ui.settings

import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.material3.Icon
import androidx.annotation.DrawableRes
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sendspindroid.R
import com.sendspindroid.ui.adaptive.FormFactor
import com.sendspindroid.ui.adaptive.LocalFormFactor
import com.sendspindroid.ui.adaptive.TvInitialFocus
import com.sendspindroid.ui.adaptive.overscanSafe

/** The categories of the settings, in the order they are shown. */
internal enum class SettingsSection(@StringRes val title: Int, @DrawableRes val icon: Int) {
    PLAYER(R.string.pref_category_player, R.drawable.ic_speaker_group),
    PAIRING(R.string.pairing_category, R.drawable.ic_lock),
    DISPLAY(R.string.pref_category_display, R.drawable.ic_display),
    AUDIO(R.string.pref_category_audio, R.drawable.ic_equalizer),
    PERFORMANCE(R.string.pref_category_performance, R.drawable.ic_bolt),
    DEBUG(R.string.pref_category_debug, R.drawable.ic_code),
    ABOUT(R.string.pref_category_about, R.drawable.ic_info),
}

/**
 * The settings on a TV: the categories at the left, and the settings of the
 * one in focus beside them. A remote moves one control at a time, so a single
 * list of every setting takes dozens of presses to cross.
 *
 * Up and Down choose a category; Right or OK goes into its settings. Left at
 * their left edge returns to the category they belong to, and so does Back,
 * which works from the controls that use Left themselves.
 *
 * @param content The settings of one category.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TvSettingsPanes(
    modifier: Modifier = Modifier,
    content: @Composable (SettingsSection) -> Unit
) {
    var selected by rememberSaveable { mutableStateOf(SettingsSection.PLAYER) }
    val entries = remember { SettingsSection.entries.associateWith { FocusRequester() } }
    val pane = remember { FocusRequester() }
    var paneHasFocus by remember { mutableStateOf(false) }
    var opening by remember { mutableStateOf(false) }

    TvInitialFocus(entries.getValue(selected))
    BackHandler(enabled = paneHasFocus) { entries.getValue(selected).requestFocus() }

    // The controls here show focus with a fill or a ring. The ripple's focus
    // tint is drawn over them, text included, and takes away its contrast.
    CompositionLocalProvider(LocalRippleConfiguration provides null) {
        Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Row(modifier = Modifier.overscanSafe()) {
                Column(
                    modifier = Modifier
                        .weight(0.32f)
                        .fillMaxHeight()
                        // Not the entry level with the setting being left
                        .focusProperties { onEnter = { entries.getValue(selected).requestFocus() } }
                        .focusGroup()
                        .selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(start = 16.dp, bottom = 16.dp)
                    )
                    SettingsSection.entries.forEach { section ->
                        SectionEntry(
                            section = section,
                            selected = section == selected,
                            onSelect = { selected = section },
                            onOpen = { opening = true },
                            modifier = Modifier
                                .focusRequester(entries.getValue(section))
                                .focusProperties { end = pane }
                        )
                    }
                }
                Spacer(modifier = Modifier.width(32.dp))
                // Each category starts at its top
                key(selected) {
                    // Here, not in the click: the entry may not have been the one
                    // selected, and its settings are not composed until now.
                    LaunchedEffect(opening) {
                        if (opening) {
                            pane.requestFocus()
                            opening = false
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.68f)
                            .fillMaxHeight()
                            .clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .onFocusChanged { paneHasFocus = it.hasFocus }
                            .focusRequester(pane)
                            .focusGroup()
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        content(selected)
                    }
                }
            }
        }
    }
}

/** One category. It is selected as it takes focus. */
@Composable
private fun SectionEntry(
    section: SettingsSection,
    selected: Boolean,
    onSelect: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val contentColor = when {
        focused -> colors.onPrimary
        selected -> colors.onSecondaryContainer
        else -> colors.onSurfaceVariant
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onSelect()
            }
            .clip(RowShape)
            .background(
                when {
                    focused -> colors.primary
                    selected -> colors.secondaryContainer
                    else -> Color.Transparent
                }
            )
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = {
                    onSelect()
                    onOpen()
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Icon(
            painter = painterResource(section.icon),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = stringResource(section.title),
            style = MaterialTheme.typography.titleMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Fills a settings row while it has focus on a TV. The touch ripple's faint
 * focus tint is hard to make out from across a room. Put it before the row's
 * click modifier; on other form factors it does nothing.
 */
internal fun Modifier.tvRowHighlight(): Modifier = composed {
    if (LocalFormFactor.current != FormFactor.TV) return@composed Modifier
    var focused by remember { mutableStateOf(false) }
    Modifier
        .onFocusChanged { focused = it.isFocused }
        .clip(RowShape)
        .background(if (focused) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
}

private val RowShape = RoundedCornerShape(16.dp)
