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
package org.meshtastic.core.ui.util

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Lets the open page hold up a tap on the tab already showing, which would otherwise drop everything above the tab's
 * root. A page with edits to lose sets [askFirst] and runs the action it is given once the user agrees to leave.
 */
class TabReselectGuard {
    var askFirst: ((leave: () -> Unit) -> Unit)? = null

    fun reselect(leave: () -> Unit) {
        askFirst?.invoke(leave) ?: leave()
    }
}

/** The guard of the tab bar around the current page; null where there is none, as in previews. */
@Suppress("CompositionLocalAllowlist") // links the tab bar to whichever page is open, across modules
val LocalTabReselectGuard = staticCompositionLocalOf<TabReselectGuard?> { null }
