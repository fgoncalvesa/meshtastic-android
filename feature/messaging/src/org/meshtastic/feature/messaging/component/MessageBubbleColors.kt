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
package org.meshtastic.feature.messaging.component

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * A chat uses two bubble colors: green for what this phone sent, gray for everyone else. Who wrote a message is on the
 * chip above it.
 *
 * On a dark surface the green container is mixed into the gray, because at full strength it leaves the status and link
 * text on it under 4.5:1.
 */
internal fun ColorScheme.messageBubble(fromLocal: Boolean): Color = when {
    !fromLocal -> surfaceContainerHigh
    surface.luminance() < DARK_SURFACE_LUMINANCE -> lerp(surfaceContainerHigh, primaryContainer, OWN_BUBBLE_DARK_MIX)
    else -> primaryContainer
}

/** The strip above a reply that quotes the original, a step away from the bubble it sits in. */
internal fun ColorScheme.messageQuote(bubble: Color): Color = lerp(bubble, onSurface, QUOTE_MIX)

private const val DARK_SURFACE_LUMINANCE = 0.5f
private const val OWN_BUBBLE_DARK_MIX = 0.35f
private const val QUOTE_MIX = 0.08f
