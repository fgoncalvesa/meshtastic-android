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
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import org.meshtastic.core.ui.theme.contrastRatio
import org.meshtastic.core.ui.theme.errorDark
import org.meshtastic.core.ui.theme.errorLight
import org.meshtastic.core.ui.theme.link
import org.meshtastic.core.ui.theme.onSurfaceDark
import org.meshtastic.core.ui.theme.onSurfaceLight
import org.meshtastic.core.ui.theme.onSurfaceVariantDark
import org.meshtastic.core.ui.theme.onSurfaceVariantLight
import org.meshtastic.core.ui.theme.primaryContainerDark
import org.meshtastic.core.ui.theme.primaryContainerLight
import org.meshtastic.core.ui.theme.surfaceContainerHighDark
import org.meshtastic.core.ui.theme.surfaceContainerHighLight
import org.meshtastic.core.ui.theme.surfaceDark
import org.meshtastic.core.ui.theme.surfaceLight
import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class MessageBubbleColorsTest {

    private val light =
        lightColorScheme(
            primaryContainer = primaryContainerLight,
            surface = surfaceLight,
            onSurface = onSurfaceLight,
            onSurfaceVariant = onSurfaceVariantLight,
            surfaceContainerHigh = surfaceContainerHighLight,
            error = errorLight,
        )

    private val dark =
        darkColorScheme(
            primaryContainer = primaryContainerDark,
            surface = surfaceDark,
            onSurface = onSurfaceDark,
            onSurfaceVariant = onSurfaceVariantDark,
            surfaceContainerHigh = surfaceContainerHighDark,
            error = errorDark,
        )

    @Test
    fun ownMessagesHaveTheirOwnColor() {
        listOf(light, dark).forEach { assertNotEquals(it.messageBubble(true), it.messageBubble(false)) }
    }

    @Test
    fun textMeetsAaContrastOnBothBubblesInBothThemes() {
        listOf(light, dark).forEach { scheme ->
            assertReadable(scheme, fromLocal = true)
            assertReadable(scheme, fromLocal = false)
        }
    }

    private fun assertReadable(scheme: ColorScheme, fromLocal: Boolean) {
        val bubble = scheme.messageBubble(fromLocal)
        listOf(scheme.onSurface, scheme.onSurfaceVariant, scheme.link, scheme.error).forEach { text ->
            val ratio = contrastRatio(text, bubble)
            assertTrue(ratio >= 4.5f, "text $text on $bubble is $ratio:1")
        }
        assertTrue(contrastRatio(scheme.onSurface, scheme.messageQuote(bubble)) >= 4.5f)
    }
}
