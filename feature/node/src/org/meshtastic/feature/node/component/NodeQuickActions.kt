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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.model.Node
import org.meshtastic.core.model.isLicensedLocal
import org.meshtastic.core.model.showsDirectMessageAction
import org.meshtastic.core.navigation.NodeDetailRoute
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.favorite
import org.meshtastic.core.resources.message
import org.meshtastic.core.resources.on_map
import org.meshtastic.core.resources.share
import org.meshtastic.core.ui.icon.Favorite
import org.meshtastic.core.ui.icon.Map
import org.meshtastic.core.ui.icon.MeshtasticIcons
import org.meshtastic.core.ui.icon.Message
import org.meshtastic.core.ui.icon.NotFavorite
import org.meshtastic.core.ui.icon.QrCode2
import org.meshtastic.feature.node.model.NodeDetailAction

/** What people come to a node's page to do: message it, see it on a map, mark it as a favorite or share it. */
@Composable
internal fun NodeQuickActions(
    node: Node,
    ourNode: Node?,
    isLocal: Boolean,
    hasConversation: Boolean,
    hasPositionLog: Boolean,
    onAction: (NodeDetailAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Hidden for a node our radio would refuse to send to: unmessagable, or no public key on file unless we are
    // licensed. An existing thread keeps it visible so a conversation is never stranded.
    val showMessageAction =
        !isLocal &&
            node.showsDirectMessageAction(hasConversation = hasConversation, localIsLicensed = ourNode.isLicensedLocal)
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val itemModifier = Modifier.weight(1f).fillMaxHeight()
        if (showMessageAction) {
            QuickAction(
                label = stringResource(Res.string.message),
                icon = MeshtasticIcons.Message,
                onClick = { onAction(NodeDetailAction.HandleNodeMenuAction(NodeMenuAction.DirectMessage(node))) },
                modifier = itemModifier,
            )
        }
        // The node's own map draws its logged positions, so there is nothing to open without any.
        if (hasPositionLog && node.validPosition != null) {
            QuickAction(
                label = stringResource(Res.string.on_map),
                icon = MeshtasticIcons.Map,
                onClick = { onAction(NodeDetailAction.Navigate(NodeDetailRoute.PositionLog(node.num))) },
                modifier = itemModifier,
            )
        }
        if (!isLocal) {
            FavoriteAction(node, onAction, itemModifier)
        }
        QuickAction(
            label = stringResource(Res.string.share),
            icon = MeshtasticIcons.QrCode2,
            onClick = { onAction(NodeDetailAction.ShareContact) },
            modifier = itemModifier,
        )
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { role = Role.Button },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        QuickActionContent(label, icon)
    }
}

@Composable
private fun FavoriteAction(node: Node, onAction: (NodeDetailAction) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier =
        modifier
            .clip(MaterialTheme.shapes.large)
            .toggleable(
                value = node.isFavorite,
                role = Role.Switch,
                onValueChange = { onAction(NodeDetailAction.HandleNodeMenuAction(NodeMenuAction.Favorite(node))) },
            ),
        shape = MaterialTheme.shapes.large,
        color = if (node.isFavorite) colors.primaryContainer else colors.secondaryContainer,
        contentColor = if (node.isFavorite) colors.onPrimaryContainer else colors.onSecondaryContainer,
    ) {
        QuickActionContent(
            label = stringResource(Res.string.favorite),
            icon = if (node.isFavorite) MeshtasticIcons.Favorite else MeshtasticIcons.NotFavorite,
        )
    }
}

@Composable
private fun QuickActionContent(label: String, icon: ImageVector) {
    Column(
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Icon(imageVector = icon, contentDescription = null)
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
