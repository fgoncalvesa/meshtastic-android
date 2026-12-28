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
package org.meshtastic.feature.map.maplibre.component

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.launch
import org.maplibre.compose.map.MapState
import org.meshtastic.core.common.util.nowSeconds
import org.meshtastic.feature.map.MapNodePolicy
import org.meshtastic.feature.map.SharedMapViewModel
import org.meshtastic.feature.map.component.MapZoomControls
import org.meshtastic.feature.map.component.MeshMapFitPadding
import org.meshtastic.feature.map.maplibre.ZOOM_STEP
import org.meshtastic.feature.map.maplibre.frameBounds
import org.meshtastic.feature.map.maplibre.nodesBoundingBox
import org.meshtastic.feature.map.maplibre.style.Basemap
import org.meshtastic.feature.map.maplibre.style.zoomRange
import org.meshtastic.feature.map.maplibre.toDpPadding
import org.meshtastic.feature.map.maplibre.zoomBy

/** Inset from the trailing edge, matching the toolbar's own inset from the top. */
private const val ZOOM_INSET = 8

/**
 * Lift above the attribution button, which is 40dp of icon plus its pill padding and shares this corner. More than the
 * cards need on the other side, where only the 23dp wordmark sits.
 *
 * The button is there either way — the small maps only collapse its credit, see [CollapsedAttributionOrnaments] — so
 * this clears it whether it is expanded or not.
 */
private const val ZOOM_BOTTOM_INSET = 56

/**
 * Zoom controls in the lower trailing corner of a map, where Google Maps draws its own.
 *
 * Every MapLibre surface calls this, so the control sits in the same place on all of them. Written as a [BoxScope]
 * extension because the placement is the point: a caller that had to align it itself would eventually align it
 * somewhere else.
 *
 * Lifted clear of the wordmark and attribution button along the bottom edge, which every map shows. See
 * [meshMapOrnaments] for why the main map carries the credit outright and the small maps behind the button.
 */
@Composable
internal fun BoxScope.MapZoom(mapState: MapState, basemap: Basemap, onShowAllNodes: (() -> Unit)? = null) {
    val scope = rememberCoroutineScope()
    val zoomRange = basemap.zoomRange()

    MapZoomControls(
        onZoomIn = { scope.launch { mapState.zoomBy(ZOOM_STEP, zoomRange) } },
        onZoomOut = { scope.launch { mapState.zoomBy(-ZOOM_STEP, zoomRange) } },
        onShowAllNodes = onShowAllNodes,
        modifier = Modifier.align(Alignment.BottomEnd).padding(end = ZOOM_INSET.dp, bottom = ZOOM_BOTTOM_INSET.dp),
    )
}

/**
 * The zoom pair, plus a button that brings every node back into view. [onBeforeShowAll] runs before the camera moves.
 */
@Composable
internal fun BoxScope.MeshMapZoom(
    mapState: MapState,
    basemap: Basemap,
    viewModel: SharedMapViewModel = metroViewModel(),
    onBeforeShowAll: () -> Unit,
) {
    val nodes by viewModel.nodesWithPosition.collectAsStateWithLifecycle()
    val filterState by viewModel.mapFilterStateFlow.collectAsStateWithLifecycle()
    val myNodeInfo by viewModel.myNodeInfo.collectAsStateWithLifecycle()
    val bounds =
        remember(nodes, filterState, myNodeInfo) {
            nodesBoundingBox(MapNodePolicy.visibleNodes(nodes, filterState, nowSeconds, myNodeInfo?.myNodeNum))
        }
    val fitPadding = MeshMapFitPadding.toDpPadding(LocalLayoutDirection.current)
    val scope = rememberCoroutineScope()

    MapZoom(
        mapState = mapState,
        basemap = basemap,
        onShowAllNodes =
        bounds?.let { box ->
            {
                onBeforeShowAll()
                scope.launch { mapState.frameBounds(box, padding = fitPadding) }
            }
        },
    )
}
