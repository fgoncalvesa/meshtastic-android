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
package org.meshtastic.feature.map.maplibre

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.map.MapState
import org.maplibre.spatialk.geojson.Position
import org.meshtastic.core.repository.MapCameraPosition
import org.meshtastic.feature.map.SharedMapViewModel
import kotlin.math.abs

/**
 * Reads back the camera the user left the map on.
 *
 * The OSMdroid map did this and the Google flavor still does; the MapLibre map lost it in the cutover even though
 * `MapPrefs.setCameraPosition` and its stored value survived untouched.
 *
 * The stored position is handed to `rememberMapState` as its initial camera rather than written to the map afterwards,
 * which is what maplibre-compose 0.16.0 made possible — a map created at the remembered position opens there instead of
 * opening on a default and then moving.
 *
 * Pair with [SaveCameraPosition], which is what keeps the value up to date.
 */
@Composable
internal fun rememberRestoredCamera(viewModel: SharedMapViewModel = metroViewModel()): RestoredCamera? {
    var restored by remember { mutableStateOf<RestoredCamera?>(null) }

    LaunchedEffect(viewModel) {
        val saved = viewModel.awaitCameraPosition()
        restored =
            RestoredCamera(
                // Older versions stored the untouched default, which then stuck: treat it as nothing stored.
                saved
                    ?.takeUnless { it.isUntouchedDefault() }
                    ?.let {
                        CameraPosition(
                            center = Position(longitude = it.longitude, latitude = it.latitude),
                            zoom = it.zoom,
                        )
                    },
            )
    }

    return restored
}

/**
 * Keeps the stored camera position in step with [mapState].
 *
 * Only writes while the camera is settled: saving mid-gesture would store every frame of a pan, and the value that
 * matters is the one the user stopped on.
 */
@Composable
internal fun SaveCameraPosition(mapState: MapState, viewModel: SharedMapViewModel = metroViewModel()) {
    LaunchedEffect(mapState, viewModel) {
        snapshotFlow { mapState.cameraPosition.takeUnless { mapState.cameraMotion.inProgress } }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { position ->
                val camera =
                    MapCameraPosition(
                        latitude = position.center.latitude,
                        longitude = position.center.longitude,
                        zoom = position.zoom,
                    )
                if (!camera.isUntouchedDefault()) viewModel.saveCameraPosition(camera)
            }
    }
}

/**
 * Whether this is the whole-world view a map opens on before anything has moved it. Storing it would count as a view
 * the user chose, and the map would never frame their nodes.
 */
internal fun MapCameraPosition.isUntouchedDefault(): Boolean =
    abs(latitude) < DEFAULT_CENTER_TOLERANCE && abs(longitude) < DEFAULT_CENTER_TOLERANCE && zoom < DEFAULT_ZOOM_CEILING

private const val DEFAULT_CENTER_TOLERANCE = 0.01

/** Above the zoom 0 default, because a wide window raises the lowest zoom the map can show. */
private const val DEFAULT_ZOOM_CEILING = 2.0

/**
 * Where the user left the map, once that is known.
 *
 * [position] is null when there was nothing stored, which is the caller's cue to frame the mesh instead. The whole
 * value is null while the answer is still being read, and the caller must do neither until it arrives.
 */
@Immutable internal class RestoredCamera(val position: CameraPosition?)
