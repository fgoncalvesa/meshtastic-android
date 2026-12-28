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

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.snapshotFlow
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import kotlinx.coroutines.flow.first
import org.meshtastic.core.model.Message

/**
 * Scrolls to the newest message that [matches], loading older pages until it turns up. Stays put when the conversation
 * ends without a match, such as for a message the word filter hides.
 */
internal suspend fun LazyListState.scrollToMessage(messages: LazyPagingItems<Message>, matches: (Message) -> Boolean) {
    while (true) {
        val index = messages.itemSnapshotList.indexOfFirst { it != null && matches(it) }
        if (index != -1) {
            // Off the bottom edge, where the jump-to-latest button would cover it.
            animateScrollToItem(index, scrollOffset = -layoutInfo.viewportSize.height / 3)
            return
        }
        val loaded = messages.itemCount
        if (loaded == 0 || messages.loadState.append.isFinished) return
        // Reading the oldest loaded message is what asks paging for the next page.
        messages[loaded - 1]
        snapshotFlow { messages.itemCount != loaded || messages.loadState.append.isFinished }.first { it }
    }
}

private val LoadState.isFinished: Boolean
    get() = this is LoadState.Error || endOfPaginationReached
