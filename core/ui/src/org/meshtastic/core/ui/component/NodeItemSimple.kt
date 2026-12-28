/*
 * Copyright (c) 2026 Meshtastic LLC
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package org.meshtastic.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.common.util.MeasurementSystem
import org.meshtastic.core.common.util.nowSeconds
import org.meshtastic.core.model.Node
import org.meshtastic.core.model.effectiveLongName
import org.meshtastic.core.model.util.toDistanceString
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.a11y_node_hops_count
import org.meshtastic.core.resources.live_update_heard
import org.meshtastic.core.resources.live_update_heard_now
import org.meshtastic.core.resources.node_list_click_label
import org.meshtastic.core.resources.node_list_long_click_label
import org.meshtastic.core.resources.node_not_heard_on_current_lora
import org.meshtastic.core.resources.signal_in_words_bad
import org.meshtastic.core.resources.signal_in_words_fair
import org.meshtastic.core.resources.signal_in_words_good
import org.meshtastic.core.resources.signal_in_words_none
import org.meshtastic.core.resources.unknown_username
import org.meshtastic.core.resources.via_mqtt
import org.meshtastic.core.ui.icon.Favorite
import org.meshtastic.core.ui.icon.MeshtasticIcons
import org.meshtastic.core.ui.theme.StatusColors.StatusYellow
import org.meshtastic.core.ui.util.LocalSnrLimit
import org.meshtastic.core.ui.util.formatAgo
import org.meshtastic.core.ui.util.label
import org.meshtastic.sdk.ConnectionState

private const val SECONDS_PER_MINUTE = 60

/** A node in plain words: name, last heard, distance, signal and battery. The numbers are on the node's page. */
@Composable
@Suppress("LongMethod")
fun NodeItemSimple(
    thisNode: Node?,
    thatNode: Node,
    distanceUnits: MeasurementSystem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    connectionState: ConnectionState? = null,
    isActive: Boolean = false,
) {
    val name = thatNode.effectiveLongName.ifEmpty { stringResource(Res.string.unknown_username) }
    val isThisNode = thisNode?.num == thatNode.num
    val distance =
        remember(thisNode, thatNode, distanceUnits) {
            thisNode?.distance(thatNode)?.takeIf { it > 0 }?.toDistanceString(distanceUnits)
        }
    val quality =
        thatNode.snrOrNull
            ?.takeIf { !isThisNode && thatNode.hopsAway == 0 && !thatNode.viaMqtt }
            ?.let { determineSignalQuality(it, LocalSnrLimit.current) }
    val description =
        buildNodeDescription(
            name = name,
            isOnline = thatNode.isOnline,
            isFavorite = thatNode.isFavorite,
            lastHeard = thatNode.lastHeard,
            role = stringResource(thatNode.user.role.label),
            hopsAway = thatNode.hopsAway,
            batteryLevel = thatNode.batteryLevel,
            distance = distance,
            snr = thatNode.snrOrNull,
            viaMqtt = thatNode.viaMqtt,
            strings = rememberNodeDescriptionStrings(hopsAway = thatNode.hopsAway),
            snrLimit = LocalSnrLimit.current,
            isUnknownUser = thatNode.isUnknownUser,
            badges = listOfNotNull(connectionState?.takeIf { isThisNode }?.let { stringResource(it.label) }),
        )

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = if (isActive) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Row(
            modifier =
            Modifier.combinedClickable(
                onClickLabel = stringResource(Res.string.node_list_click_label),
                role = Role.Button,
                onClick = onClick,
                onLongClickLabel = stringResource(Res.string.node_list_long_click_label),
                onLongClick = onLongClick,
            )
                .semantics { contentDescription = description }
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NodeChip(node = thatNode)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SimpleNameRow(thatNode, name)
                val whereabouts =
                    if (isThisNode && connectionState != null) {
                        stringResource(connectionState.label)
                    } else {
                        listOfNotNull(nodeHeardText(thatNode), distance?.takeIf { !isThisNode }, hopsText(thatNode))
                            .joinToString(", ")
                    }
                if (whereabouts.isNotEmpty()) {
                    Text(
                        text = whereabouts,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (quality != null) {
                    Text(
                        text = stringResource(quality.inWords),
                        style = MaterialTheme.typography.bodyMedium,
                        color = quality.textColor,
                    )
                }
                if (!isThisNode && thatNode.isUnheardOnCurrentLora) {
                    Text(
                        text = stringResource(Res.string.node_not_heard_on_current_lora),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if ((thatNode.batteryLevel ?: 0) > 0) {
                // No voltage here: the percentage answers the everyday question.
                MaterialBatteryInfo(level = thatNode.batteryLevel, contentColor = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun SimpleNameRow(node: Node, name: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = name,
            modifier = Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.titleMedium,
            fontStyle = if (node.isUnknownUser) FontStyle.Italic else FontStyle.Normal,
            textDecoration = TextDecoration.LineThrough.takeIf { node.isIgnored },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (node.isFavorite) {
            Icon(
                imageVector = MeshtasticIcons.Favorite,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.StatusYellow,
            )
        }
    }
}

/** "Heard 5 min ago", or null for a node that was never heard. */
@Composable
fun nodeHeardText(node: Node): String? = when {
    node.lastHeard <= 0 -> null
    nowSeconds - node.lastHeard < SECONDS_PER_MINUTE -> stringResource(Res.string.live_update_heard_now)
    else -> stringResource(Res.string.live_update_heard, formatAgo(node.lastHeard))
}

@Composable
private fun hopsText(node: Node): String? = when {
    node.viaMqtt -> stringResource(Res.string.via_mqtt)
    node.hopsAway > 0 -> pluralStringResource(Res.plurals.a11y_node_hops_count, node.hopsAway, node.hopsAway)
    else -> null
}

/** The signal rating as a short sentence, such as "Good signal". */
val Quality.inWords: StringResource
    get() =
        when (this) {
            Quality.GOOD -> Res.string.signal_in_words_good
            Quality.FAIR -> Res.string.signal_in_words_fair
            Quality.BAD -> Res.string.signal_in_words_bad
            Quality.NONE -> Res.string.signal_in_words_none
        }
