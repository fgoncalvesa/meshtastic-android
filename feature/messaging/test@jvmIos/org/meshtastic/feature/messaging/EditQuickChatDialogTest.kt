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
package org.meshtastic.feature.messaging

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import org.meshtastic.core.model.QuickChatAction
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class EditQuickChatDialogTest {

    @Test
    fun keepsTheNameTypedBeforeTheMessage() = runComposeUiTest {
        openNewQuickChat()

        field(NAME).performTextInput("home")
        field(MESSAGE).performTextInput("On my way")

        field(NAME).assertTextContains("HOME")
    }

    @Test
    fun namesItFromTheMessageOtherwise() = runComposeUiTest {
        openNewQuickChat()

        field(MESSAGE).performTextInput("On my way")

        field(NAME).assertTextContains("OYY")
    }

    private fun ComposeUiTest.field(index: Int) = onAllNodes(hasSetTextAction())[index]

    private fun ComposeUiTest.openNewQuickChat() = setContent {
        MaterialTheme {
            EditQuickChatDialog(action = QuickChatAction(position = 0), onSave = {}, onDelete = {}, onDismiss = {})
        }
    }

    private companion object {
        const val NAME = 0
        const val MESSAGE = 1
    }
}
