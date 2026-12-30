package com.sendspindroid.ui.main.components

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sendspindroid.R
import com.sendspindroid.model.ConnectionType
import com.sendspindroid.model.LocalConnection
import com.sendspindroid.model.UnifiedServer
import com.sendspindroid.ui.adaptive.AdaptiveDefaults
import com.sendspindroid.ui.adaptive.FormFactor
import com.sendspindroid.ui.adaptive.LocalFormFactor
import com.sendspindroid.ui.adaptive.tvFocusRing
import com.sendspindroid.ui.theme.SendSpinTheme
import com.sendspindroid.ui.theme.statusOnline
import com.sendspindroid.ui.theme.statusWarning

/**
 * Server status for UI display.
 */
enum class ServerItemStatus {
    DISCONNECTED,
    ONLINE,      // Server discovered on network but not connected
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    ERROR
}

/**
 * A server list item card showing server info and connection methods.
 *
 * A long press opens the server's menu. On a TV, holding OK does too, but
 * nothing tells the user so, and remote apps send each press's down and up
 * back to back, so there a More options button beside the card opens it as
 * well, one D-pad step to the right of the card.
 *
 * @param onLongClick opens the menu. Null for a card that has none: a long
 *   press, or OK held down, is then a click, and a TV shows no More button.
 */
@Composable
fun ServerListItem(
    server: UnifiedServer,
    status: ServerItemStatus,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onQuickConnectClick: (() -> Unit)? = null,
    reconnectAttempt: Int? = null,
    reconnectMaxAttempts: Int? = null
) {
    val formFactor = LocalFormFactor.current
    val isTv = formFactor == FormFactor.TV
    // A TV is read from across the room; elsewhere the styles' own sizes.
    val nameSize = if (isTv) AdaptiveDefaults.bodyTextSize(formFactor) else TextUnit.Unspecified
    val detailSize = if (isTv) AdaptiveDefaults.captionTextSize(formFactor) else TextUnit.Unspecified

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Card(
            modifier = Modifier
                .weight(1f)
                // Less than the usual focus scale: the card is wide, and the
                // More options button sits beside it.
                .tvFocusRing(shape = CardShape, focusScale = 1.03f)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                ),
            shape = CardShape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ServerIcon(status = status)

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = server.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = nameSize,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (server.isDefaultServer) {
                            Icon(
                                painter = painterResource(R.drawable.ic_star),
                                contentDescription = stringResource(R.string.accessibility_default_server),
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.size(2.dp))

                    // Status text or last connected
                    val subtitleText = when {
                        status == ServerItemStatus.CONNECTING -> stringResource(R.string.connecting)
                        status == ServerItemStatus.RECONNECTING && reconnectAttempt != null && reconnectMaxAttempts != null ->
                            stringResource(R.string.reconnecting_progress, reconnectAttempt, reconnectMaxAttempts)
                        status == ServerItemStatus.CONNECTED -> stringResource(R.string.connected)
                        server.isDiscovered -> server.local?.address ?: ""
                        else -> server.formattedLastConnected
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = detailSize,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Quick Connect (for discovered servers). Not on a TV: inside
                // the card's focus target the D-pad cannot reach it, and OK on
                // the card connects already.
                if (!isTv && server.isDiscovered && onQuickConnectClick != null && status != ServerItemStatus.CONNECTING) {
                    Spacer(modifier = Modifier.width(12.dp))
                    AssistChip(
                        onClick = onQuickConnectClick,
                        label = { Text(stringResource(R.string.quick_connect)) },
                        shape = CircleShape,
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = null
                    )
                }
            }
        }

        // Beside the card, not inside it, so that each is one D-pad stop.
        if (isTv && onLongClick != null) {
            Spacer(modifier = Modifier.width(16.dp))
            IconButton(
                onClick = onLongClick,
                modifier = Modifier.tvFocusRing(shape = CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.accessibility_server_options, server.name)
                )
            }
        }
    }
}

private val CardShape = RoundedCornerShape(20.dp)

/** The server's icon, with a dot on its corner for the connection status. */
@Composable
private fun ServerIcon(status: ServerItemStatus) {
    Box {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_speaker_group),
                contentDescription = null,
                modifier = Modifier.size(26.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        StatusIndicator(
            status = status,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 3.dp, y = 3.dp)
                // Cut out of the icon by a ring in the card's colour
                .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                .padding(3.dp)
        )
    }
}

/**
 * Status indicator dot showing server connection status.
 */
@Composable
private fun StatusIndicator(
    status: ServerItemStatus,
    modifier: Modifier = Modifier
) {
    val color = when (status) {
        ServerItemStatus.DISCONNECTED -> MaterialTheme.colorScheme.outline
        ServerItemStatus.ONLINE -> MaterialTheme.colorScheme.statusOnline
        ServerItemStatus.CONNECTING -> MaterialTheme.colorScheme.tertiary
        ServerItemStatus.CONNECTED -> MaterialTheme.colorScheme.statusOnline
        ServerItemStatus.RECONNECTING -> MaterialTheme.colorScheme.statusWarning
        ServerItemStatus.ERROR -> MaterialTheme.colorScheme.error
    }

    Surface(
        modifier = modifier.size(12.dp),
        shape = CircleShape,
        color = color
    ) {}
}

// ============================================================================
// Previews
// ============================================================================

@Preview(showBackground = true)
@Composable
private fun ServerListItemSavedPreview() {
    SendSpinTheme {
        ServerListItem(
            server = UnifiedServer(
                id = "1",
                name = "Living Room Speaker",
                lastConnectedMs = System.currentTimeMillis() - 2 * 60 * 60 * 1000,
                local = LocalConnection("192.168.1.100:8927"),
                isDefaultServer = true
            ),
            status = ServerItemStatus.ONLINE,
            onClick = {},
            onLongClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ServerListItemDiscoveredPreview() {
    SendSpinTheme {
        ServerListItem(
            server = UnifiedServer(
                id = "2",
                name = "Kitchen Speaker",
                local = LocalConnection("192.168.1.101:8927"),
                isDiscovered = true
            ),
            status = ServerItemStatus.ONLINE,
            onClick = {},
            onLongClick = {},
            onQuickConnectClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ServerListItemConnectingPreview() {
    SendSpinTheme {
        ServerListItem(
            server = UnifiedServer(
                id = "3",
                name = "Bedroom Speaker",
                local = LocalConnection("192.168.1.102:8927")
            ),
            status = ServerItemStatus.CONNECTING,
            onClick = {},
            onLongClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ServerListItemReconnectingPreview() {
    SendSpinTheme {
        ServerListItem(
            server = UnifiedServer(
                id = "4",
                name = "Office Speaker",
                local = LocalConnection("192.168.1.103:8927")
            ),
            status = ServerItemStatus.RECONNECTING,
            onClick = {},
            onLongClick = {},
            reconnectAttempt = 2,
            reconnectMaxAttempts = 5
        )
    }
}
