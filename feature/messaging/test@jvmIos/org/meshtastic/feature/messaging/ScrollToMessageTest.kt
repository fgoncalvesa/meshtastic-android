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

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.meshtastic.core.model.Message
import org.meshtastic.core.model.MessageStatus
import org.meshtastic.core.ui.component.preview.NodePreviewParameterProvider
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A search result or a replied-to message is often older than the pages the conversation opened with. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class ScrollToMessageTest {

    private val node = NodePreviewParameterProvider().minnieMouse
    private val listState = LazyListState()
    private lateinit var scope: CoroutineScope
    private lateinit var messages: LazyPagingItems<Message>

    // Paging presents its pages on the main dispatcher.
    @BeforeTest fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest fun resetMain() = Dispatchers.resetMain()

    @Test
    fun loadsOlderPagesUntilTheMessageTurnsUp() = runComposeUiTest {
        openConversation()

        val job = scrollTo(packetId = 5)
        waitUntil { job.isCompleted }
        waitForIdle()

        onNodeWithText("message 5").assertIsDisplayed()
    }

    @Test
    fun staysPutWhenTheConversationHasNoSuchMessage() = runComposeUiTest {
        openConversation()

        val job = scrollTo(packetId = MESSAGE_COUNT + 1)
        waitUntil { job.isCompleted }
        waitForIdle()

        assertEquals(MESSAGE_COUNT, messages.itemCount)
        assertEquals(0, listState.firstVisibleItemIndex)
    }

    private fun ComposeUiTest.scrollTo(packetId: Int): Job {
        lateinit var job: Job
        runOnIdle { job = scope.launch { listState.scrollToMessage(messages) { it.packetId == packetId } } }
        return job
    }

    private fun ComposeUiTest.openConversation() {
        val pager = Pager(PagingConfig(pageSize = PAGE_SIZE, initialLoadSize = PAGE_SIZE)) { Source() }
        setContent {
            scope = rememberCoroutineScope()
            messages = pager.flow.collectAsLazyPagingItems()
            MaterialTheme {
                MessageListPaged(
                    state =
                    MessageListPagedState(
                        nodes = listOf(node),
                        ourNode = node,
                        messages = messages,
                        selectedIds = mutableStateOf(emptySet()),
                        contactKey = "0^all",
                    ),
                    handlers = MessageListHandlers({ _, _ -> }, { _, _ -> }, {}, {}, {}, {}),
                    modifier = Modifier.height(400.dp),
                    listState = listState,
                )
            }
        }
        waitUntil { onAllNodesWithText("message $MESSAGE_COUNT").fetchSemanticsNodes().isNotEmpty() }
    }

    /** Newest first, a page at a time, keyed by the number of messages already loaded. */
    private inner class Source : PagingSource<Int, Message>() {
        override fun getRefreshKey(state: PagingState<Int, Message>): Int? = null

        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Message> {
            val start = params.key ?: 0
            val end = (start + params.loadSize).coerceAtMost(MESSAGE_COUNT)
            return LoadResult.Page(
                data = (start until end).map { message(MESSAGE_COUNT - it) },
                prevKey = null,
                nextKey = end.takeIf { it < MESSAGE_COUNT },
            )
        }
    }

    private fun message(number: Int) = Message(
        text = "message $number",
        time = "10:00",
        fromLocal = false,
        status = MessageStatus.RECEIVED,
        snr = 2.5f,
        rssi = -90,
        hopsAway = 0,
        uuid = number.toLong(),
        receivedTime = 0L,
        node = node,
        read = true,
        routingError = 0,
        packetId = number,
        emojis = emptyList(),
        replyId = null,
        viaMqtt = false,
    )

    private companion object {
        const val PAGE_SIZE = 10
        const val MESSAGE_COUNT = 100
    }
}
