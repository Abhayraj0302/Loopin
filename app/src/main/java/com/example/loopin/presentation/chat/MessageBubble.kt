package com.example.loopin.presentation.chat

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.loopin.core.util.DateTimeUtils
import com.example.loopin.domain.model.Message
import com.example.loopin.domain.model.ReplyInfo
import com.example.loopin.ui.components.Base64Image
import com.example.loopin.ui.components.TypingDots
import com.example.loopin.ui.components.popIn
import com.example.loopin.ui.theme.BgBase
import com.example.loopin.ui.theme.OrangePrimary
import com.example.loopin.ui.theme.Surface2
import com.example.loopin.ui.theme.Surface3
import com.example.loopin.ui.theme.TextPrimary
import com.example.loopin.ui.theme.TextSecondary
import kotlinx.coroutines.launch

private enum class DeliveryState { Sending, Sent, Read }

/** Everything a bubble can ask the screen to do. */
internal class MessageCallbacks(
    val onImageClick: (Message) -> Unit,
    val onLongClick: (Message) -> Unit,
    val onSwipeToReply: (Message) -> Unit,
    val onQuoteClick: (messageId: String) -> Unit,
    val onReactionClick: (Message, String) -> Unit
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class)
@Composable
internal fun MessageBubble(
    message: Message,
    isOwnMessage: Boolean,
    isRead: Boolean,
    startsGroup: Boolean,
    endsGroup: Boolean,
    currentUserId: String,
    otherUserName: String,
    isHighlighted: Boolean,
    isPhotoOpen: Boolean,
    canReply: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    callbacks: MessageCallbacks,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isImage = message.isImage
    val tail = if (endsGroup) 4.dp else 18.dp
    val shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isOwnMessage) 18.dp else tail,
        bottomEnd = if (isOwnMessage) tail else 18.dp
    )
    val baseColor = if (isOwnMessage) OrangePrimary else Surface2
    val bubbleColor by animateColorAsState(
        targetValue = if (isHighlighted) lerp(baseColor, Color.White, 0.3f) else baseColor,
        animationSpec = tween(350),
        label = "bubbleColor"
    )

    // Dragging a message to the right reveals a reply arrow; letting go past the
    // threshold starts a reply to it.
    val swipeOffset = remember { Animatable(0f) }
    val swipeEnabled = canReply && !message.isDeleted && !message.isPending
    val currentMessage by rememberUpdatedState(message)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (startsGroup) 8.dp else 2.dp)
            .pointerInput(swipeEnabled) {
                if (!swipeEnabled) return@pointerInput
                val threshold = 56.dp.toPx()
                var armed = false
                detectHorizontalDragGestures(
                    onDragStart = { armed = false },
                    onDragEnd = {
                        if (armed) callbacks.onSwipeToReply(currentMessage)
                        scope.launch { swipeOffset.animateTo(0f, spring(dampingRatio = 0.7f)) }
                    },
                    onDragCancel = { scope.launch { swipeOffset.animateTo(0f) } },
                    onHorizontalDrag = { change, dragAmount ->
                        val next = (swipeOffset.value + dragAmount).coerceIn(0f, threshold * 1.5f)
                        if (next > 0f) change.consume()
                        if (!armed && next >= threshold) {
                            armed = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        } else if (armed && next < threshold) {
                            armed = false
                        }
                        scope.launch { swipeOffset.snapTo(next) }
                    }
                )
            }
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Reply,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 4.dp)
                .size(22.dp)
                .graphicsLayer {
                    val progress = (swipeOffset.value / 56.dp.toPx()).coerceIn(0f, 1f)
                    alpha = progress
                    scaleX = 0.5f + progress * 0.5f
                    scaleY = 0.5f + progress * 0.5f
                }
        )

        Column(
            modifier = Modifier
                .align(if (isOwnMessage) Alignment.CenterEnd else Alignment.CenterStart)
                .graphicsLayer { translationX = swipeOffset.value },
            horizontalAlignment = if (isOwnMessage) Alignment.End else Alignment.Start
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 290.dp)
                    .clip(shape)
                    .background(bubbleColor)
                    .combinedClickable(
                        onClick = { if (isImage) callbacks.onImageClick(message) },
                        onLongClick = { if (!message.isDeleted) callbacks.onLongClick(message) }
                    )
                    .padding(
                        if (isImage) PaddingValues(4.dp) else PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                    )
            ) {
                message.replyTo?.takeIf { !message.isDeleted }?.let { reply ->
                    ReplyQuote(
                        reply = reply,
                        isInOwnBubble = isOwnMessage,
                        authorName = if (reply.senderId == currentUserId) "You" else otherUserName,
                        onClick = { callbacks.onQuoteClick(reply.messageId) },
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }

                when {
                    message.isDeleted -> DeletedMessageText(isOwnMessage)
                    isImage -> MessageImage(message, isPhotoOpen, sharedTransitionScope)
                    else -> Text(
                        text = message.text,
                        color = Color.White,
                        fontSize = 15.sp,
                        lineHeight = 20.sp
                    )
                }

                val metaColor = if (isOwnMessage) Color.White.copy(alpha = 0.75f) else TextSecondary
                Row(
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(
                            top = 3.dp,
                            end = if (isImage) 6.dp else 0.dp,
                            bottom = if (isImage) 2.dp else 0.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val timeText = remember(message.timestamp) {
                        DateTimeUtils.formatMessageTime(message.timestamp)
                    }
                    Text(text = timeText, color = metaColor, fontSize = 11.sp)

                    if (isOwnMessage && !message.isDeleted) {
                        Spacer(Modifier.width(4.dp))
                        DeliveryTick(
                            state = when {
                                message.isPending -> DeliveryState.Sending
                                isRead -> DeliveryState.Read
                                else -> DeliveryState.Sent
                            },
                            metaColor = metaColor
                        )
                    }
                }
            }

            if (message.reactions.isNotEmpty() && !message.isDeleted) {
                ReactionChips(
                    message = message,
                    currentUserId = currentUserId,
                    onClick = { emoji -> callbacks.onReactionClick(message, emoji) },
                    modifier = Modifier
                        .offset(y = (-5).dp)
                        .padding(horizontal = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun DeliveryTick(state: DeliveryState, metaColor: Color) {
    AnimatedContent(
        targetState = state,
        transitionSpec = {
            (fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.5f)) togetherWith
                (fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.5f))
        },
        label = "deliveryTick"
    ) { current ->
        Icon(
            imageVector = when (current) {
                DeliveryState.Sending -> Icons.Filled.Schedule
                DeliveryState.Sent -> Icons.Filled.Done
                DeliveryState.Read -> Icons.Filled.DoneAll
            },
            contentDescription = when (current) {
                DeliveryState.Sending -> "Sending"
                DeliveryState.Sent -> "Sent"
                DeliveryState.Read -> "Read"
            },
            // "Read" is solid white: the usual blue is hard to see on the orange bubble.
            tint = if (current == DeliveryState.Read) Color.White else metaColor,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun DeletedMessageText(isOwnMessage: Boolean) {
    val color = if (isOwnMessage) Color.White.copy(alpha = 0.8f) else TextSecondary
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Block, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (isOwnMessage) "You deleted this message" else "This message was deleted",
            color = color,
            fontSize = 14.sp,
            fontStyle = FontStyle.Italic
        )
    }
}

/** The small block at the top of a reply that shows what is being answered. */
@Composable
private fun ReplyQuote(
    reply: ReplyInfo,
    isInOwnBubble: Boolean,
    authorName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isInOwnBubble) Color.White else OrangePrimary
    Row(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.18f))
            .clickable(onClick = onClick)
    ) {
        Box(
            Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(accent)
        )
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
            Text(
                text = authorName,
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = reply.text,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReactionChips(
    message: Message,
    currentUserId: String,
    onClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val counts = remember(message.reactions) {
        message.reactions.values.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }
    }
    val mine = message.reactions[currentUserId]

    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        counts.forEach { (emoji, count) ->
            androidx.compose.runtime.key(emoji) {
                Surface(
                    onClick = { onClick(emoji) },
                    shape = CircleShape,
                    color = Surface3,
                    border = BorderStroke(1.5.dp, if (emoji == mine) OrangePrimary else BgBase),
                    modifier = Modifier.popIn()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(emoji, fontSize = 13.sp)
                        if (count > 1) {
                            Spacer(Modifier.width(3.dp))
                            Text(count.toString(), color = TextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun MessageImage(
    message: Message,
    isPhotoOpen: Boolean,
    sharedTransitionScope: SharedTransitionScope
) {
    val context = LocalContext.current
    var failed by remember(message.id) { mutableStateOf(false) }

    if (failed) {
        Text(
            "Couldn't load this photo",
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
        return
    }

    // The stored dimensions reserve the right space up front, so the list doesn't jump
    // when the picture appears.
    val aspectRatio = if (message.mediaWidth > 0 && message.mediaHeight > 0) {
        (message.mediaWidth.toFloat() / message.mediaHeight).coerceIn(0.6f, 1.8f)
    } else {
        1f
    }
    val request = remember(message.id) {
        ImageRequest.Builder(context)
            .data(Base64Image(message.id, message.mediaUrl))
            .memoryCacheKey(message.id)
            .crossfade(true)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = "Photo",
        contentScale = ContentScale.Crop,
        onError = { failed = true },
        modifier = with(sharedTransitionScope) {
            Modifier
                .width(250.dp)
                .aspectRatio(aspectRatio)
                // While the photo is open full screen, this copy steps aside so the
                // picture appears to travel between the two places.
                .sharedElementWithCallerManagedVisibility(
                    rememberSharedContentState(photoSharedKey(message.id)),
                    visible = !isPhotoOpen
                )
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black.copy(alpha = 0.2f))
        }
    )
}

@Composable
internal fun TypingBubble(modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().padding(top = 8.dp)) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp))
                .background(Surface2)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            TypingDots()
        }
    }
}

@Composable
internal fun DateHeader(date: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(color = Surface2, shape = RoundedCornerShape(16.dp)) {
            Text(
                text = date,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
