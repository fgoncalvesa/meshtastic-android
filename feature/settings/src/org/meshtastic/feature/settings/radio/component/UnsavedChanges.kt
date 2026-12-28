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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.discard_changes
import org.meshtastic.core.resources.keep_editing
import org.meshtastic.core.resources.unsaved_changes_message
import org.meshtastic.core.resources.unsaved_changes_title
import org.meshtastic.core.ui.component.MeshtasticResourceDialog
import org.meshtastic.core.ui.component.PreferenceFooter
import org.meshtastic.core.ui.util.LocalTabReselectGuard

/**
 * Asks before leaving a settings page while [hasUnsavedChanges], on the system back gesture, on a tap on the tab
 * already showing, and on the returned action, which the page's up arrow must use. [onDiscard] runs before [onBack], or
 * before the tab goes back to its root, when the user chooses to leave.
 */
@Composable
internal fun confirmLeavingUnsaved(hasUnsavedChanges: Boolean, onDiscard: () -> Unit, onBack: () -> Unit): () -> Unit {
    var asking by rememberSaveable { mutableStateOf(false) }
    // What the tab bar was about to do when it asked; null when the way out is [onBack].
    var reselectTab by remember { mutableStateOf<(() -> Unit)?>(null) }

    val reselectGuard = LocalTabReselectGuard.current
    DisposableEffect(reselectGuard, hasUnsavedChanges) {
        val ask: (() -> Unit) -> Unit = { leave ->
            reselectTab = leave
            asking = true
        }
        if (hasUnsavedChanges) reselectGuard?.askFirst = ask
        // A page sliding out may go after the next one has set its own.
        onDispose { if (reselectGuard?.askFirst === ask) reselectGuard.askFirst = null }
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = hasUnsavedChanges,
        onBackCompleted = { asking = true },
    )

    if (asking) {
        MeshtasticResourceDialog(
            titleRes = Res.string.unsaved_changes_title,
            messageRes = Res.string.unsaved_changes_message,
            confirmTextRes = Res.string.discard_changes,
            dismissTextRes = Res.string.keep_editing,
            onConfirm = {
                asking = false
                onDiscard()
                reselectTab?.invoke() ?: onBack()
            },
            onDismiss = {
                asking = false
                reselectTab = null
            },
        )
    }

    return { if (hasUnsavedChanges) asking = true else onBack() }
}

/** Discard and save buttons, pinned under a settings page while it has something to save. */
@Composable
internal fun UnsavedChangesBar(
    visible: Boolean,
    enabled: Boolean,
    saveText: String,
    onDiscard: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    saveEnabled: Boolean = true,
) {
    AnimatedVisibility(
        modifier = modifier.fillMaxWidth(),
        visible = visible,
        enter =
        fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
            expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
        exit =
        fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
            shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
    ) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            PreferenceFooter(
                enabled = enabled && visible,
                positiveEnabled = saveEnabled,
                negativeText = stringResource(Res.string.discard_changes),
                onNegativeClicked = onDiscard,
                positiveText = saveText,
                onPositiveClicked = onSave,
            )
        }
    }
}
