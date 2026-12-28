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
package org.meshtastic.feature.settings.radio.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import com.squareup.wire.Message
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.connect_radio_to_change_settings
import org.meshtastic.core.resources.save_and_restart
import org.meshtastic.core.resources.save_changes
import org.meshtastic.core.ui.component.ListScrollbar
import org.meshtastic.core.ui.component.MainAppBar
import org.meshtastic.feature.settings.radio.RadioConfigState
import org.meshtastic.feature.settings.radio.RebootBehavior
import org.meshtastic.feature.settings.radio.ResponseState
import org.meshtastic.feature.settings.search.FieldFocusRequest
import org.meshtastic.feature.settings.search.LocalSettingsFieldFocus

/** The local radio's settings open read-only while disconnected; remote-admin screens never show the prompt. */
internal val RadioConfigState.connectPromptVisible: Boolean
    get() = !connected && isLocal

@Suppress("LongMethod")
@Composable
fun <T : Message<T, *>> RadioConfigScreenList(
    title: String,
    onBack: () -> Unit,
    responseState: ResponseState<Any>,
    onDismissPacketResponse: () -> Unit,
    configState: ConfigState<T>,
    enabled: Boolean,
    onSave: (T) -> Unit,
    modifier: Modifier = Modifier,
    saveEnabled: Boolean = enabled,
    showConnectPrompt: Boolean = false,
    rebootBehavior: RebootBehavior = RebootBehavior.MAY_RESTART,
    actions: @Composable () -> Unit = {},
    additionalDirtyCheck: () -> Boolean = { false },
    onDiscard: () -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val hasUnsavedChanges = configState.isDirty || additionalDirtyCheck()
    val discard = {
        configState.reset()
        onDiscard()
    }
    val onLeave =
        confirmLeavingUnsaved(
            // A save in flight still compares as unsaved until the radio's answer lands. The page can be edited while
            // its own values are being read, though, and those edits count.
            hasUnsavedChanges = hasUnsavedChanges && !responseState.coversPage(),
            onDiscard = discard,
            onBack = onBack,
        )

    Box(modifier = modifier) {
        Scaffold(
            topBar = {
                MainAppBar(
                    title = title,
                    canNavigateUp = true,
                    onNavigateUp = onLeave,
                    ourNode = null,
                    showNodeChip = false,
                    actions = actions,
                    onClickChip = {},
                )
            },
            bottomBar = {
                UnsavedChangesBar(
                    visible = hasUnsavedChanges,
                    enabled = enabled,
                    saveEnabled = saveEnabled,
                    saveText =
                    if (rebootBehavior == RebootBehavior.ALWAYS) {
                        stringResource(Res.string.save_and_restart)
                    } else {
                        stringResource(Res.string.save_changes)
                    },
                    onDiscard = {
                        focusManager.clearFocus()
                        discard()
                    },
                    onSave = {
                        focusManager.clearFocus()
                        if (saveEnabled) onSave(configState.value)
                    },
                )
            },
        ) { innerPadding ->
            val listState = rememberLazyListState()
            val fieldFocus = LocalSettingsFieldFocus.current
            val requestedField = fieldFocus?.pending?.collectAsState()?.value
            val keyIndex = remember { FieldKeyIndex() }
            var highlightActive by remember { mutableStateOf(false) }
            val tintAlpha = if (highlightActive) HIGHLIGHT_ALPHA else 0f
            val tint =
                animateColorAsState(
                    targetValue = MaterialTheme.colorScheme.primary.copy(alpha = tintAlpha),
                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                    label = "fieldHighlight",
                )
            val highlight = remember(tint) { FieldHighlight(tint) }

            // A request for a key no item carries stays pending until the screen closes, and the screen just opens.
            // The card scroll composes the row; a second scroll then centers the row, however deep in the card it sits.
            // Scrolling clamps at the list ends, so a row near the top or bottom goes only as far as the list allows.
            // Consuming must not cancel the landing, so only a newer request restarts it.
            LaunchedEffect(fieldFocus) {
                val focus = fieldFocus ?: return@LaunchedEffect
                focus.pending.filterNotNull().collectLatest { request ->
                    val key = request.key
                    val target =
                        snapshotFlow { listState.layoutInfo.totalItemsCount }
                            .map { keyIndex.indexOf(key) }
                            .first { it != null } ?: return@collectLatest
                    listState.animateScrollToItem(target)
                    focus.consume(request)
                    highlight.key = key
                    highlightActive = true
                    val offset =
                        withTimeoutOrNull(PLACEMENT_WAIT_MILLIS) {
                            snapshotFlow { highlight.placements to highlight.offsetToCenter(key) }
                                .map { it.second }
                                .filterNotNull()
                                .first()
                        }
                    offset?.let { listState.animateScrollBy(it) }
                    delay(HIGHLIGHT_HOLD_MILLIS)
                    highlightActive = false
                }
            }
            // Leaving clears only the request this screen saw, never a newer one made for the next destination.
            val seenRequest = remember { mutableStateOf<FieldFocusRequest?>(null) }
            SideEffect { if (requestedField != null) seenRequest.value = requestedField }
            DisposableEffect(fieldFocus) { onDispose { fieldFocus?.clear(seenRequest.value) } }

            CompositionLocalProvider(LocalFieldHighlight provides highlight) {
                // Tab walks the fields on a hardware keyboard; a text field would otherwise insert it as a character.
                Box(
                    modifier =
                    Modifier.padding(innerPadding).fillMaxSize().onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown || event.key != Key.Tab) {
                            return@onPreviewKeyEvent false
                        }
                        val direction = if (event.isShiftPressed) FocusDirection.Previous else FocusDirection.Next
                        focusManager.moveFocus(direction)
                        true
                    },
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().onGloballyPositioned { highlight.listCoordinates = it },
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        keyIndex.reset()
                        val recording = FieldKeyRecordingScope(this, keyIndex, highlight)
                        if (showConnectPrompt) {
                            recording.item {
                                Text(
                                    text = stringResource(Res.string.connect_radio_to_change_settings),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        recording.content()
                    }
                    ListScrollbar(listState)
                }
            }
        }

        LoadingOverlay(state = responseState)

        if (responseState is ResponseState.Success || responseState is ResponseState.Error) {
            PacketResponseStateDialog(
                state = responseState,
                onDismiss = onDismissPacketResponse,
                rebootBehavior = rebootBehavior,
            )
        }
    }
}
