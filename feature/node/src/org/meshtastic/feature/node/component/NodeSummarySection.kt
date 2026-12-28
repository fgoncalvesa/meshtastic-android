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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.common.util.MeasurementSystem
import org.meshtastic.core.common.util.MetricFormatter
import org.meshtastic.core.model.Node
import org.meshtastic.core.model.NodeSecurityIndicator
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.battery
import org.meshtastic.core.resources.distance
import org.meshtastic.core.resources.node_sort_last_heard
import org.meshtastic.core.resources.powered
import org.meshtastic.core.resources.security
import org.meshtastic.core.resources.signal
import org.meshtastic.core.resources.weather
import org.meshtastic.core.ui.component.determineSignalQuality
import org.meshtastic.core.ui.component.inWords
import org.meshtastic.core.ui.component.nodeHeardText
import org.meshtastic.core.ui.component.textColor
import org.meshtastic.core.ui.component.title
import org.meshtastic.core.ui.icon.BatteryEmpty
import org.meshtastic.core.ui.icon.Distance
import org.meshtastic.core.ui.icon.History
import org.meshtastic.core.ui.icon.Lock
import org.meshtastic.core.ui.icon.MeshtasticIcons
import org.meshtastic.core.ui.icon.Snr
import org.meshtastic.core.ui.icon.Temperature
import org.meshtastic.core.ui.util.LocalNoiseFloor
import org.meshtastic.core.ui.util.LocalSnrLimit

private const val MAX_BATTERY_PERCENT = 100

/** The everyday answers about a node, in words. A line the node has no reading for is left out. */
@Composable
internal fun NodeSummarySection(
    node: Node,
    ourNode: Node?,
    displayUnits: MeasurementSystem,
    isFahrenheit: Boolean,
    isLocal: Boolean,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            if (!isLocal) {
                SummaryItem(
                    label = stringResource(Res.string.node_sort_last_heard),
                    value = nodeHeardText(node),
                    icon = MeshtasticIcons.History,
                )
                SignalItem(node)
            }
            SummaryItem(
                label = stringResource(Res.string.battery),
                value = batteryText(node.batteryLevel),
                icon = MeshtasticIcons.BatteryEmpty,
            )
            if (!isLocal) {
                SummaryItem(
                    label = stringResource(Res.string.distance),
                    value = ourNode?.takeIf { (it.distance(node) ?: 0) > 0 }?.distanceStr(node, displayUnits),
                    icon = MeshtasticIcons.Distance,
                )
            }
            SummaryItem(
                label = stringResource(Res.string.weather),
                value = weatherText(node, isFahrenheit),
                icon = MeshtasticIcons.Temperature,
            )
            SummaryItem(
                label = stringResource(Res.string.security),
                value = stringResource(NodeSecurityIndicator.of(node, isOwnNode = isLocal).title),
                icon = MeshtasticIcons.Lock,
            )
        }
    }
}

@Composable
private fun SummaryItem(label: String, value: String?, icon: ImageVector) {
    if (!value.isNullOrEmpty()) InfoItem(label = label, value = value, icon = icon)
}

/** Only for a node heard directly: a relayed packet's signal is the relay's, not this node's. */
@Composable
private fun SignalItem(node: Node) {
    val snr = node.snrOrNull?.takeIf { node.hopsAway == 0 && !node.viaMqtt } ?: return
    val quality = determineSignalQuality(snr, LocalSnrLimit.current, node.rssiOrNull, LocalNoiseFloor.current)
    InfoItem(
        label = stringResource(Res.string.signal),
        value = stringResource(quality.inWords),
        valueColor = quality.textColor,
        icon = MeshtasticIcons.Snr,
    )
}

/** The firmware reports more than 100% while a node runs on external power. */
@Composable
private fun batteryText(level: Int?): String? = when {
    level == null || level <= 0 -> null
    level > MAX_BATTERY_PERCENT -> stringResource(Res.string.powered)
    else -> MetricFormatter.percent(level)
}

private fun weatherText(node: Node, isFahrenheit: Boolean): String {
    val metrics = node.environmentMetrics
    return listOfNotNull(
        metrics.temperature?.let { MetricFormatter.temperature(it, isFahrenheit) },
        metrics.relative_humidity?.takeIf { it > 0f }?.let { MetricFormatter.humidity(it) },
    )
        .joinToString(", ")
}
