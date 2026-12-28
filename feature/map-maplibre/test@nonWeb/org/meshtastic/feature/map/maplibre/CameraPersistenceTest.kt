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

import org.meshtastic.core.repository.MapCameraPosition
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CameraPersistenceTest {
    @Test
    fun `the world view the map opens on is not a view the user chose`() {
        assertTrue(MapCameraPosition(latitude = 0.0, longitude = 0.0, zoom = 0.0).isUntouchedDefault())
        assertTrue(MapCameraPosition(latitude = 0.0, longitude = 0.0, zoom = 1.2).isUntouchedDefault())
    }

    @Test
    fun `a view the user moved to is kept`() {
        assertFalse(MapCameraPosition(latitude = 0.0, longitude = 0.0, zoom = 8.0).isUntouchedDefault())
        assertFalse(MapCameraPosition(latitude = 45.0, longitude = -122.0, zoom = 1.0).isUntouchedDefault())
    }
}
