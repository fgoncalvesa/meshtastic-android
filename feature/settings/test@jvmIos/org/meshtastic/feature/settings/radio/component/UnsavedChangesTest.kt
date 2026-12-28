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

import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.getString
import org.meshtastic.core.resources.keep_editing
import org.meshtastic.core.resources.navigate_back
import org.meshtastic.core.resources.save_changes
import org.meshtastic.core.resources.unsaved_changes_title
import org.meshtastic.core.ui.theme.AppTheme
import org.meshtastic.feature.settings.radio.ResponseState
import org.meshtastic.proto.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class UnsavedChangesTest {
    private lateinit var configState: ConfigState<Config.LoRaConfig>
    private var leaves = 0

    private fun ComposeUiTest.showScreen() = setContent {
        AppTheme {
            configState = rememberConfigState(Config.LoRaConfig.Builder().build())
            RadioConfigScreenList(
                title = "LoRa",
                onBack = { leaves++ },
                responseState = ResponseState.Empty,
                onDismissPacketResponse = {},
                configState = configState,
                enabled = true,
                onSave = {},
            ) {
                items(count = 40) { Text("Field $it", Modifier.height(48.dp)) }
            }
        }
    }

    private fun ComposeUiTest.edit() = runOnIdle {
        configState.value = configState.value.newBuilder().also { wb -> wb.hop_limit = 2 }.build()
    }

    @Test
    fun `leaving an untouched page does not ask`() = runComposeUiTest {
        showScreen()

        onNodeWithContentDescription(getString(Res.string.navigate_back)).performClick()

        runOnIdle { assertEquals(1, leaves) }
    }

    @Test
    fun `Save stays on screen at the top of a long page`() = runComposeUiTest {
        showScreen()
        edit()

        onNodeWithText("Field 0").assertIsDisplayed()
        onNodeWithText(getString(Res.string.save_changes)).assertIsDisplayed()
    }

    @Test
    fun `leaving an edited page asks and keeps the edit when told to`() = runComposeUiTest {
        showScreen()
        edit()

        onNodeWithContentDescription(getString(Res.string.navigate_back)).performClick()
        onNodeWithText(getString(Res.string.unsaved_changes_title)).assertIsDisplayed()
        onNodeWithText(getString(Res.string.keep_editing)).performClick()

        onNodeWithText(getString(Res.string.unsaved_changes_title)).assertDoesNotExist()
        runOnIdle {
            assertEquals(0, leaves)
            assertTrue(configState.isDirty)
        }
    }
}
