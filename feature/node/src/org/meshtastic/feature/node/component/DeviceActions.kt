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
package org.meshtastic.feature.node.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.common.util.MeasurementSystem
import org.meshtastic.core.model.Node
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.ignore
import org.meshtastic.core.resources.live_update_track_in
import org.meshtastic.core.resources.mute_notifications
import org.meshtastic.core.resources.node_manage
import org.meshtastic.core.resources.remove
import org.meshtastic.core.ui.component.ListItem
import org.meshtastic.core.ui.component.SwitchListItem
import org.meshtastic.core.ui.icon.Delete
import org.meshtastic.core.ui.icon.DoDisturb
import org.meshtastic.core.ui.icon.MeshtasticIcons
import org.meshtastic.core.ui.icon.Notifications
import org.meshtastic.core.ui.icon.VolumeOff
import org.meshtastic.core.ui.icon.VolumeUp
import org.meshtastic.feature.node.model.LogsType
import org.meshtastic.feature.node.model.NodeDetailAction
import org.meshtastic.proto.Telemetry

@Composable
fun DeviceActions(
    node: Node,
    ourNode: Node?,
    lastTracerouteTime: Long?,
    lastRequestNeighborsTime: Long?,
    availableLogs: Set<LogsType>,
    onAction: (NodeDetailAction) -> Unit,
    displayUnits: MeasurementSystem,
    isFahrenheit: Boolean,
    modifier: Modifier = Modifier,
    isLocal: Boolean = false,
    hasConversation: Boolean = false,
    airQualityHistory: List<Telemetry> = emptyList(),
    canRequestNeighborInfo: Boolean = false,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        NodeQuickActions(
            node = node,
            ourNode = ourNode,
            isLocal = isLocal,
            hasConversation = hasConversation,
            hasPositionLog = LogsType.POSITIONS in availableLogs,
            onAction = onAction,
        )
        NodeSummarySection(
            node = node,
            ourNode = ourNode,
            displayUnits = displayUnits,
            isFahrenheit = isFahrenheit,
            isLocal = isLocal,
        )

        TelemetricActionsSection(
            node = node,
            ourNode = ourNode,
            availableLogs = availableLogs,
            lastTracerouteTime = lastTracerouteTime,
            lastRequestNeighborsTime = lastRequestNeighborsTime,
            displayUnits = displayUnits,
            isFahrenheit = isFahrenheit,
            onAction = onAction,
            isLocal = isLocal,
            airQualityHistory = airQualityHistory,
            canRequestNeighborInfo = canRequestNeighborInfo,
        )
    }
}

/** Muting, ignoring and removing a node, kept at the end of the page because they are rarely needed. */
@Composable
fun NodeManagementSection(
    node: Node,
    ourNode: Node?,
    trackedInLiveUpdate: Boolean?,
    onAction: (NodeDetailAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(title = Res.string.node_manage, modifier = modifier) {
        ManagementActions(
            node = node,
            canMute = canMuteFrom(ourNode),
            trackedInLiveUpdate = trackedInLiveUpdate,
            onAction = onAction,
        )
    }
}

@Composable
private fun ManagementActions(
    node: Node,
    canMute: Boolean,
    trackedInLiveUpdate: Boolean?,
    onAction: (NodeDetailAction) -> Unit,
) {
    Column {
        // Null where Live Updates do not exist; an ignored node cannot be tracked.
        if (trackedInLiveUpdate != null && !node.isIgnored) {
            SwitchListItem(
                text = stringResource(Res.string.live_update_track_in),
                leadingIcon = MeshtasticIcons.Notifications,
                checked = trackedInLiveUpdate,
                onClick = { onAction(NodeDetailAction.TrackInLiveUpdate(node.num, track = !trackedInLiveUpdate)) },
            )
        }

        SwitchListItem(
            text = stringResource(Res.string.ignore),
            leadingIcon = MeshtasticIcons.DoDisturb,
            checked = node.isIgnored,
            onClick = { onAction(NodeDetailAction.HandleNodeMenuAction(NodeMenuAction.Ignore(node))) },
        )

        if (canMute) {
            SwitchListItem(
                text = stringResource(Res.string.mute_notifications),
                leadingIcon =
                if (node.isMuted) {
                    MeshtasticIcons.VolumeOff
                } else {
                    MeshtasticIcons.VolumeUp
                },
                checked = node.isMuted,
                onClick = { onAction(NodeDetailAction.HandleNodeMenuAction(NodeMenuAction.Mute(node))) },
            )
        }

        ListItem(
            text = stringResource(Res.string.remove),
            leadingIcon = MeshtasticIcons.Delete,
            trailingIcon = null,
            textColor = MaterialTheme.colorScheme.error,
            leadingIconTint = MaterialTheme.colorScheme.error,
            onClick = { onAction(NodeDetailAction.HandleNodeMenuAction(NodeMenuAction.Remove(node))) },
        )
    }
}
