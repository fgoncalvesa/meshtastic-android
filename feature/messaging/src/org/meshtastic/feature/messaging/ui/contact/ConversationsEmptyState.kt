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
package org.meshtastic.feature.messaging.ui.contact

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.conversations_empty_hint
import org.meshtastic.core.resources.conversations_empty_title
import org.meshtastic.core.resources.set_up_connection
import org.meshtastic.core.ui.component.EmptyState
import org.meshtastic.core.ui.icon.Conversations
import org.meshtastic.core.ui.icon.MeshtasticIcons
import kotlin.time.Duration.Companion.milliseconds

/** Stored conversations also start out as an empty list, so this waits for them before saying there are none. */
private val LOAD_GRACE = 500.milliseconds

/** What the conversations list says before any radio has been connected; its channels and messages come from one. */
@Composable
internal fun ConversationsEmptyState(onNavigateToConnections: () -> Unit, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(LOAD_GRACE)
        visible = true
    }
    if (!visible) return

    EmptyState(
        icon = MeshtasticIcons.Conversations,
        title = stringResource(Res.string.conversations_empty_title),
        supportingText = stringResource(Res.string.conversations_empty_hint),
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        action = { Button(onClick = onNavigateToConnections) { Text(stringResource(Res.string.set_up_connection)) } },
    )
}
