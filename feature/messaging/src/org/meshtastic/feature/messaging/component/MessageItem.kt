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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isSensitiveData
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.common.util.DateFormatter
import org.meshtastic.core.model.Message
import org.meshtastic.core.model.MessageStatus
import org.meshtastic.core.model.Node
import org.meshtastic.core.model.Reaction
import org.meshtastic.core.model.effectiveLongName
import org.meshtastic.core.model.isAckProofForged
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.a11y_message_from
import org.meshtastic.core.resources.action_react_with_emoji
import org.meshtastic.core.resources.action_select_message
import org.meshtastic.core.resources.action_show_message_status
import org.meshtastic.core.resources.action_view_original_message
import org.meshtastic.core.resources.filter_message_label
import org.meshtastic.core.resources.message_translated_label
import org.meshtastic.core.resources.reply
import org.meshtastic.core.resources.security_channel_key_message
import org.meshtastic.core.resources.security_signed_verified
import org.meshtastic.core.ui.component.AutoLinkText
import org.meshtastic.core.ui.component.HighlightedText
import org.meshtastic.core.ui.component.NodeChip
import org.meshtastic.core.ui.component.TransportIcon
import org.meshtastic.core.ui.emoji.EmojiPickerDialog
import org.meshtastic.core.ui.icon.FormatQuote
import org.meshtastic.core.ui.icon.HopCount
import org.meshtastic.core.ui.icon.LockOpen
import org.meshtastic.core.ui.icon.MeshtasticIcons
import org.meshtastic.core.ui.icon.Reply
import org.meshtastic.core.ui.icon.ShieldCheck
import org.meshtastic.core.ui.theme.MessageItemColors
import org.meshtastic.core.ui.theme.OffgridPalette
import org.meshtastic.core.ui.theme.StatusColors.StatusGreen
import org.meshtastic.core.ui.theme.StatusColors.StatusYellow
import org.meshtastic.core.ui.theme.StatusColors.StatusYellowText
import org.meshtastic.core.ui.util.createClipEntry
import org.meshtastic.feature.messaging.receivedRelayNode

internal const val MESSAGE_STATUS_LABEL_TEST_TAG = "message_status_label"

/** Selects the persisted compact label or formats the raw display instant with platform date/time conventions. */
internal fun formatMessageTimestamp(
    message: Message,
    showFullMessageTimestamp: Boolean,
    fullDateTimeFormatter: (Long) -> String = DateFormatter::formatDateTimeShort,
): String = if (showFullMessageTimestamp) {
    fullDateTimeFormatter(message.displayTime)
} else {
    message.time
}

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongMethod", "CyclomaticComplexMethod")
@Composable
fun MessageItem(
    modifier: Modifier = Modifier,
    node: Node,
    ourNode: Node,
    message: Message,
    selected: Boolean,
    inSelectionMode: Boolean = false,
    onReply: () -> Unit = {},
    sendReaction: (String) -> Unit = {},
    onShowReactions: () -> Unit = {},
    showUserName: Boolean = true,
    showFullMessageTimestamp: Boolean = false,
    emojis: List<Reaction> = emptyList(),
    quickEmojis: List<String> = listOf("👍", "👎", "😂", "🔥", "❤️", "😮"),
    /** False for an archived conversation: existing reactions still render, but none can be added. */
    canReact: Boolean = true,
    /** False for an archived conversation: its channel is gone, so there is nothing to reply into. */
    canReply: Boolean = true,
    /**
     * Hoisted so the list can keep at most one bar open and close it on a tap anywhere else; owning it here would leave
     * every row's bar independent, and none of them able to see a tap outside their own bubble.
     */
    quickReactionsOpen: Boolean = false,
    onQuickReactionsOpenChange: (Boolean) -> Unit = {},
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    onDoubleClick: () -> Unit = {},
    onSelect: () -> Unit = {},
    onDelete: () -> Unit = {},
    onClickChip: (Node) -> Unit = {},
    resolveMention: (String) -> Node? = { null },
    onNavigateToOriginalMessage: (Int) -> Unit = {},
    onStatusClick: () -> Unit = {},
    hasSamePrev: Boolean = false,
    hasSameNext: Boolean = false,
    searchQuery: String = "",
    translationAvailable: Boolean = false,
    isDirectMessage: Boolean = false,
    /** Names the node behind a relay byte; called only when the actions sheet opens. */
    resolveRelay: (Int?) -> String? = { null },
    onTranslate: () -> Unit = {},
    onToggleTranslation: () -> Unit = {},
) = Column(
    modifier =
    modifier
        .fillMaxWidth()
        // Wider gap between sender groups, tight spacing within a group, so runs read as one unit.
        .padding(
            top =
            if (hasSamePrev) {
                2.dp
            } else {
                10.dp
            },
        ),
) {
    var activeSheet by remember { mutableStateOf<ActiveSheet?>(null) }
    val clipboardManager = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    val isLocal = node.num == ourNode.num
    val timestamp = formatMessageTimestamp(message, showFullMessageTimestamp)
    val statusString = message.getStatusStringRes(isDirectMessage)
    val isDirectImplicitAck = message.status == MessageStatus.DELIVERED && isDirectMessage
    val isRetryableFailure = message.status == MessageStatus.ERROR && message.isStatusRetryable(isDirectMessage)
    val isForgedAck = isAckProofForged(message.ackProofStatus)
    // While searching, always show the original text — FTS matches and highlights apply to it, not the translation.
    val showsTranslation = message.showTranslated && message.translatedText != null && searchQuery.isEmpty()
    val bodyText = message.displayedText(searching = searchQuery.isNotEmpty())
    if (activeSheet != null) {
        KeepRowInList()
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            sheetState = sheetState,
            // The color of the rows in it.
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            when (activeSheet) {
                ActiveSheet.Actions -> {
                    MessageActionsContent(
                        quickEmojis = if (canReact) quickEmojis else emptyList(),
                        canReply = canReply,
                        onReply = {
                            activeSheet = null
                            onReply()
                        },
                        onReact = { emoji ->
                            activeSheet = null
                            sendReaction(emoji)
                        },
                        onMoreReactions = { activeSheet = ActiveSheet.Emoji },
                        onCopy = {
                            activeSheet = null
                            coroutineScope.launch {
                                clipboardManager.setClipEntry(createClipEntry(bodyText, "message"))
                            }
                        },
                        onSelect = {
                            activeSheet = null
                            onSelect()
                        },
                        onDelete = {
                            activeSheet = null
                            onDelete()
                        },
                        statusString = statusString,
                        status =
                        if (isLocal) {
                            message.status
                        } else {
                            null
                        },
                        // Mesh time (rx_time), matching the bubble header. receivedTime is when this phone
                        // pulled the packet off the node, which is misleading after an offline backlog sync.
                        timestamp = timestamp,
                        // A sent message's relay is the ack's, shown in its status dialog instead.
                        relay =
                        if (message.fromLocal) {
                            null
                        } else {
                            resolveRelay(
                                receivedRelayNode(
                                    message.relayNode,
                                    message.hopsAway,
                                    message.viaMqtt,
                                    message.transportMechanism,
                                ),
                            )
                        },
                        snr = message.snr.takeIf { !isLocal && message.isHeardDirectly },
                        rssi = message.rssi.takeIf { !isLocal && message.isHeardDirectly },
                        xeddsaSigned = message.xeddsaSigned,
                        channelKeyEncrypted = message.channelKeyEncrypted,
                        ackProofStatus = message.ackProofStatus,
                        onStatus = onStatusClick,
                        translationRowState = translationRowStateFor(message, translationAvailable),
                        onTranslate = {
                            activeSheet = null
                            onTranslate()
                        },
                        onToggleTranslation = {
                            activeSheet = null
                            onToggleTranslation()
                        },
                    )
                }

                ActiveSheet.Emoji -> {
                    EmojiPickerDialog(
                        onDismiss = { activeSheet = null },
                        onConfirm = { emoji ->
                            activeSheet = null
                            sendReaction(emoji)
                        },
                    )
                }

                null -> {}
            }
        }
    }

    val containsBel = message.text.contains('\u0007')

    // Fades toward the background while other messages are being picked, and for a message the word filter caught.
    val isMuted = message.filtered || (inSelectionMode && !selected)
    val bubbleColor = MaterialTheme.colorScheme.messageBubble(message.fromLocal, faded = isMuted)
    val bubbleScheme = MaterialTheme.colorScheme.onMessageBubble(bubbleColor)
    val containerColor =
        if (isMuted) lerp(bubbleColor, MaterialTheme.colorScheme.surface, MUTED_BUBBLE_FADE) else bubbleColor
    // Not primary: that is the color of the bubble itself on a sent message.
    val selectedBorder = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface) else null
    val contentColor = bubbleScheme.onSurface
    val metadataStyle = MaterialTheme.typography.labelSmall
    val messageShape =
        getMessageBubbleShape(
            cornerRadius = 18.dp,
            isSender = message.fromLocal,
            hasSamePrev = hasSamePrev,
            hasSameNext = hasSameNext,
        )
    val messageModifier =
        Modifier.padding(horizontal = 12.dp)
            .then(
                if (containsBel) {
                    Modifier.border(2.dp, color = MessageItemColors.Red, shape = messageShape)
                } else {
                    Modifier
                },
            )
    val senderName = if (message.fromLocal) ourNode.effectiveLongName else node.effectiveLongName
    val messageA11yText = stringResource(Res.string.a11y_message_from, senderName, bodyText)
    val selectLabel = stringResource(Res.string.action_select_message)
    val reactLabel = stringResource(Res.string.action_react_with_emoji)
    // Timestamp lives in the group header (Google Chat pattern) rather than inside every bubble; grouping is
    // time-windowed upstream, so the header time is always close to every message in the run.
    if (showUserName) {
        if (message.fromLocal) {
            Text(
                text = timestamp,
                modifier = Modifier.align(Alignment.End).padding(end = 12.dp, bottom = 2.dp),
                style = metadataStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                NodeChip(node = node, onClick = onClickChip)
                Text(
                    text = node.effectiveLongName,
                    modifier = Modifier.weight(1f, fill = false),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = timestamp, style = metadataStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    // Reactions live on the bubble, where the eye already is, instead of behind a modal that covers the
    // conversation.
    // Reached by long press or double tap; neither sends anything on its own, because a reaction is a real packet
    // on a
    // duty-cycled radio. The overflow button keeps the full actions sheet one tap away.
    AnimatedVisibility(
        // Stays available on an archived conversation even though its emoji are gone: this bar carries the only
        // route to the actions sheet, and copy, select, delete and status all still apply to archived messages.
        visible = quickReactionsOpen && !inSelectionMode,
        modifier = Modifier.align(if (message.fromLocal) Alignment.End else Alignment.Start),
    ) {
        Surface(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
            shape = MaterialTheme.shapes.largeIncreased,
            tonalElevation = 3.dp,
            shadowElevation = 2.dp,
        ) {
            QuickEmojiRow(
                quickEmojis = quickEmojis,
                onReact = { emoji ->
                    onQuickReactionsOpenChange(false)
                    sendReaction(emoji)
                },
                onMoreReactions = {
                    onQuickReactionsOpenChange(false)
                    activeSheet = ActiveSheet.Emoji
                },
                onMoreActions = {
                    onQuickReactionsOpenChange(false)
                    activeSheet = ActiveSheet.Actions
                },
            )
        }
    }

    val onBubbleLongClick = {
        onLongClick()
        if (!inSelectionMode) onQuickReactionsOpenChange(true)
    }

    val haptics = LocalHapticFeedback.current
    val swipeThresholdPx = with(LocalDensity.current) { REPLY_SWIPE_THRESHOLD.toPx() }
    // Drag toward the reading direction, so the gesture reads the same way under RTL.
    val swipeSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val swipeOffset = remember(message.uuid) { Animatable(0f) }
    val settleSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    var swipeArmed by remember(message.uuid) { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        // An archived conversation cannot send, so the swipe neither renders nor arms. Left in place it would buzz
        // at the threshold and then drop the reply silently.
        if (canReply) {
            ReplySwipeAffordance(
                progress = (swipeOffset.value * swipeSign / swipeThresholdPx).coerceIn(0f, 1f),
                modifier = Modifier.align(if (message.fromLocal) Alignment.CenterEnd else Alignment.CenterStart),
            )
        }
        Surface(
            modifier =
            Modifier.align(if (message.fromLocal) Alignment.CenterEnd else Alignment.CenterStart)
                .graphicsLayer { translationX = swipeOffset.value }
                .pointerInput(message.uuid, inSelectionMode, canReply) {
                    if (inSelectionMode || !canReply) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val reached = swipeOffset.value * swipeSign >= swipeThresholdPx
                            swipeArmed = false
                            // Fire before animating home: Animatable serializes mutations, so a fresh drag
                            // would
                            // cancel the settle coroutine and take the reply with it.
                            if (reached) onReply()
                            coroutineScope.launch { swipeOffset.animateTo(0f, settleSpec) }
                        },
                        onDragCancel = {
                            swipeArmed = false
                            coroutineScope.launch { swipeOffset.animateTo(0f, settleSpec) }
                        },
                    ) { change, dragAmount ->
                        // detectHorizontalDragGestures already applies horizontal touch slop, so this tests
                        // direction, not axis: claim the gesture only while dragging toward reply, so a
                        // back-swipe still reaches whatever is behind.
                        val next = (swipeOffset.value + dragAmount) * swipeSign
                        if (next > 0f) change.consume()
                        val clamped = next.coerceIn(0f, swipeThresholdPx * REPLY_SWIPE_OVERDRAG) * swipeSign
                        coroutineScope.launch { swipeOffset.snapTo(clamped) }
                        val reached = clamped * swipeSign >= swipeThresholdPx
                        if (reached != swipeArmed) {
                            swipeArmed = reached
                            if (reached) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                }
                // Reserve space on the opposite side and cap the width so bubbles never span the
                // whole screen (keeps sender sides scannable on phones and wide layouts alike).
                .padding(
                    start = if (!message.fromLocal) 0.dp else 36.dp,
                    end = if (message.fromLocal) 0.dp else 36.dp,
                )
                .widthIn(max = 480.dp)
                .then(messageModifier)
                .clip(messageShape)
                .combinedClickable(
                    onClickLabel = if (inSelectionMode) selectLabel else null,
                    onClick = { if (quickReactionsOpen) onQuickReactionsOpenChange(false) else onClick() },
                    onLongClickLabel = if (inSelectionMode) selectLabel else reactLabel,
                    onLongClick = onBubbleLongClick,
                    onDoubleClick = {
                        onDoubleClick()
                        if (!inSelectionMode) onQuickReactionsOpenChange(!quickReactionsOpen)
                    },
                )
                .semantics(mergeDescendants = true) {
                    contentDescription = messageA11yText
                    role = Role.Button
                    isSensitiveData = true
                },
            color = containerColor,
            contentColor = contentColor,
            // Bubble corners follow the sender side and grouping with neighboring messages.
            shape = messageShape,
            border = selectedBorder,
        ) {
            MaterialTheme(colorScheme = bubbleScheme) {
                Column(modifier = Modifier.width(IntrinsicSize.Max)) {
                    OriginalMessageSnippet(
                        modifier = Modifier.fillMaxWidth(),
                        message = message,
                        ourNode = ourNode,
                        bubbleColor = containerColor,
                        onNavigateToOriginalMessage = onNavigateToOriginalMessage,
                    )

                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        if (searchQuery.isNotEmpty()) {
                            HighlightedText(
                                text = message.text,
                                query = searchQuery,
                                style = MaterialTheme.typography.bodyLarge,
                                color = contentColor,
                            )
                        } else {
                            val mentionDisplayName =
                                remember(resolveMention) {
                                    { id: String ->
                                        resolveMention(id)?.let {
                                            it.effectiveLongName.ifEmpty { it.user.short_name }
                                        }
                                    }
                                }
                            AutoLinkText(
                                text = bodyText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = contentColor,
                                mentionName = mentionDisplayName,
                                onMentionClick = { id -> resolveMention(id)?.let(onClickChip) },
                            )
                        }

                        Row(
                            modifier = Modifier.padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (!message.fromLocal) {
                                // All mesh diagnostics (signature, hops, transport) grouped in one compact
                                // run.
                                DiagnosticsRow {
                                    // XEdDSA is only set on verified broadcasts, never DMs, so a DM never shows
                                    // this.
                                    if (message.xeddsaSigned) {
                                        Icon(
                                            imageVector = MeshtasticIcons.ShieldCheck,
                                            contentDescription =
                                            stringResource(Res.string.security_signed_verified),
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.StatusGreen,
                                        )
                                    }
                                    // The conversation's lock claims public-key encryption; this reply did not have
                                    // it.
                                    if (message.channelKeyEncrypted) {
                                        Icon(
                                            imageVector = MeshtasticIcons.LockOpen,
                                            contentDescription =
                                            stringResource(Res.string.security_channel_key_message),
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.StatusYellow,
                                        )
                                    }
                                    TransportIcon(
                                        transport = message.transportMechanism,
                                        viaMqtt = message.viaMqtt,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    // A message heard directly has its signal in the actions sheet.
                                    if (!message.isHeardDirectly) {
                                        Icon(
                                            imageVector = MeshtasticIcons.HopCount,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = if (message.hopsAway >= 0) message.hopsAway.toString() else "?",
                                            style = metadataStyle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            if (containsBel) {
                                Text(text = "\uD83D\uDD14")
                            }
                            if (message.filtered) {
                                Text(
                                    text = stringResource(Res.string.filter_message_label),
                                    style = metadataStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (showsTranslation) {
                                Text(
                                    text = stringResource(Res.string.message_translated_label),
                                    style = metadataStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (message.fromLocal) {
                                MessageStatusLabel(
                                    status = message.status ?: MessageStatus.UNKNOWN,
                                    text = stringResource(statusString.second),
                                    metadataStyle = metadataStyle,
                                    isWarning = isDirectImplicitAck || isRetryableFailure || isForgedAck,
                                    onStatusClick = onStatusClick,
                                    onLongClick = onBubbleLongClick,
                                    longClickLabel = if (inSelectionMode) selectLabel else reactLabel,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    ReactionRow(
        modifier =
        Modifier.align(if (message.fromLocal) Alignment.End else Alignment.Start)
            .padding(
                top = 2.dp,
                start = if (!message.fromLocal) 12.dp else 48.dp,
                end = if (message.fromLocal) 12.dp else 48.dp,
            ),
        reactions = if (message.fromLocal) emojis.reversed() else emojis,
        myId = ourNode.user.id,
        canReact = canReact,
        onSendReaction = sendReaction,
        onShowReactions = onShowReactions,
    )
}

/** Only a radio we hear ourselves has a signal reading; over hops or MQTT it belongs to the last leg. */
private val Message.isHeardDirectly: Boolean
    get() = hopsAway == 0 && !viaMqtt

private const val MUTED_BUBBLE_FADE = 0.5f

/** Drag distance at which a horizontal swipe on a bubble commits to a reply. */
private val REPLY_SWIPE_THRESHOLD = 64.dp

/** How far past the threshold the bubble may still be dragged, so the gesture has some give. */
private const val REPLY_SWIPE_OVERDRAG = 1.5f

/** Reply arrow revealed behind a bubble as it is dragged; [progress] runs 0..1 up to the commit threshold. */
@Composable
private fun ReplySwipeAffordance(progress: Float, modifier: Modifier = Modifier) {
    if (progress <= 0f) return
    Icon(
        imageVector = MeshtasticIcons.Reply,
        contentDescription = null,
        modifier = modifier.padding(horizontal = 14.dp).size(20.dp).alpha(progress),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private enum class ActiveSheet {
    Actions,
    Emoji,
}

internal val MessageStatusColorKey = SemanticsPropertyKey<Color>("MessageStatusColor")

/** Row grouping a received message's mesh diagnostics (signature, hops, transport). */
@Composable
private fun DiagnosticsRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        content = content,
    )
}

@Composable
private fun MessageStatusLabel(
    status: MessageStatus,
    text: String,
    metadataStyle: TextStyle,
    isWarning: Boolean,
    onStatusClick: () -> Unit,
    onLongClick: () -> Unit,
    longClickLabel: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val onBlue = colorScheme.surface == OffgridPalette.Blue
    // The icon carries the color; the words only take one when something went wrong.
    val textColor =
        when {
            isWarning -> if (onBlue) OnBlueBubble.Warning else colorScheme.StatusYellowText
            status == MessageStatus.ERROR -> colorScheme.error
            else -> colorScheme.onSurfaceVariant
        }
    val statusColor = if (onBlue) textColor else messageStatusColor(status, isWarning = isWarning)
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .testTag(MESSAGE_STATUS_LABEL_TEST_TAG)
            .semantics { this[MessageStatusColorKey] = statusColor }
            // The touch target reaches over the text of a short message, so a long press does what it does there.
            .combinedClickable(
                onClickLabel = stringResource(Res.string.action_show_message_status),
                role = Role.Button,
                onClick = onStatusClick,
                onLongClickLabel = longClickLabel,
                onLongClick = onLongClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        MessageStatusIcon(
            status = status,
            modifier = Modifier.size(14.dp),
            tint = statusColor,
            includeContentDescription = false,
        )
        Text(
            text = text,
            modifier = Modifier.weight(1f, fill = false),
            style = metadataStyle,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun translationRowStateFor(message: Message, translationAvailable: Boolean): TranslationRowState? = when {
    // Toggling a persisted translation is just a DB flag flip — offer it even when
    // the translation engine is no longer available for the current locale.
    message.translatedText != null ->
        if (message.showTranslated) TranslationRowState.ShowOriginal else TranslationRowState.ShowTranslation

    !translationAvailable || message.text.isBlank() -> null

    else -> TranslationRowState.Translate
}

@Composable
private fun OriginalMessageSnippet(
    message: Message,
    ourNode: Node,
    bubbleColor: Color,
    onNavigateToOriginalMessage: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val originalMessage = message.originalMessage
    if (originalMessage != null && originalMessage.packetId != 0) {
        val originalMessageNode = if (originalMessage.fromLocal) ourNode else originalMessage.node
        val replyContainerColor = MaterialTheme.colorScheme.messageQuote(bubbleColor)
        val replyContentColor = MaterialTheme.colorScheme.onSurface
        // Rectangle shape — the outer message bubble's Surface clips to its
        // rounded corners, so the reply header inherits the correct top radii
        // automatically and stays square on the bottom where body text follows.
        val viewOriginalLabel = stringResource(Res.string.action_view_original_message)
        Surface(
            modifier =
            modifier
                .fillMaxWidth()
                // clickable makes this its own a11y node, so the bubble's isSensitiveData doesn't reach it
                .clickable(onClickLabel = viewOriginalLabel, role = Role.Button) {
                    onNavigateToOriginalMessage(originalMessage.packetId)
                }
                .semantics { isSensitiveData = true },
            contentColor = replyContentColor,
            color = replyContainerColor,
            shape = RectangleShape,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    MeshtasticIcons.FormatQuote,
                    contentDescription = stringResource(Res.string.reply),
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = originalMessageNode.user.short_name,
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = originalMessage.text,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
