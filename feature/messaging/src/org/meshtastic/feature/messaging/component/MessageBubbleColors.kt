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
import org.meshtastic.core.ui.theme.OffgridPalette
import org.meshtastic.core.ui.theme.primaryDark
import org.meshtastic.core.ui.theme.primaryLight

/**
 * A chat uses two bubble colors: blue for what this phone sent, gray for everyone else. Who wrote a message is on the
 * chip above it.
 *
 * A [faded] bubble is about to be mixed into the background, where white text would be lost, so it takes the pale
 * container instead of solid blue. So does a dynamic or event scheme, in its own color. On a dark surface that
 * container is mixed into the gray, because at full strength it leaves the status and link text on it under 4.5:1.
 */
internal fun ColorScheme.messageBubble(fromLocal: Boolean, faded: Boolean = false): Color = when {
    !fromLocal -> surfaceContainerHigh

    !faded && isAppScheme -> OffgridPalette.Blue

    surface.luminance() < DARK_SURFACE_LUMINANCE ->
        lerp(surfaceContainerHigh, primaryContainer, OWN_BUBBLE_DARK_MIX)

    else -> primaryContainer
}

/** The scheme for what is drawn on [bubble]: this one, or light text when the bubble is solid blue. */
internal fun ColorScheme.onMessageBubble(bubble: Color): ColorScheme = if (bubble == OffgridPalette.Blue) {
    copy(
        surface = bubble,
        onSurface = Color.White,
        onSurfaceVariant = OnBlueBubble.Secondary,
        error = OnBlueBubble.Error,
    )
} else {
    this
}

/** The strip above a reply that quotes the original, a step away from the bubble it sits in. */
internal fun ColorScheme.messageQuote(bubble: Color): Color =
    if (bubble == OffgridPalette.Blue) lerp(bubble, Color.Black, QUOTE_MIX) else lerp(bubble, onSurface, QUOTE_MIX)

/** Text and icon tones that hold 4.5:1 on a solid blue bubble, which the usual status colors do not. */
internal object OnBlueBubble {
    val Secondary = Color(0xFFF0F3FF)
    val Warning = Color(0xFFFFE9C2)
    val Error = Color(0xFFFFE0DB)
}

private val ColorScheme.isAppScheme: Boolean
    get() = primary == primaryLight || primary == primaryDark

private const val DARK_SURFACE_LUMINANCE = 0.5f
private const val OWN_BUBBLE_DARK_MIX = 0.35f
private const val QUOTE_MIX = 0.08f
