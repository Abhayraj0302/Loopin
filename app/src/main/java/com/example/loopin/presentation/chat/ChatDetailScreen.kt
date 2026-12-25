package com.example.loopin.presentation.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.loopin.core.util.DateTimeUtils
import com.example.loopin.core.util.epochDayOf
import com.example.loopin.domain.model.Message
import com.example.loopin.ui.components.FloatingEmoji
import com.example.loopin.ui.components.InitialsAvatar
import com.example.loopin.ui.components.OfflineBanner
import com.example.loopin.ui.components.avatarSharedKey
import com.example.loopin.ui.components.sharedNavElement
import com.example.loopin.ui.theme.BgBase
import com.example.loopin.ui.theme.DividerSubtle
import com.example.loopin.ui.theme.Error
import com.example.loopin.ui.theme.OrangePrimary
import com.example.loopin.ui.theme.Success
import com.example.loopin.ui.theme.Surface2
import com.example.loopin.ui.theme.Surface3
import com.example.loopin.ui.theme.TextPrimary
import com.example.loopin.ui.theme.TextSecondary
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Messages from the same person less than this far apart are drawn as one group. */
private const val GROUP_WINDOW_MILLIS = 5 * 60 * 1000L

private const val TYPING_ITEM_KEY = "typing_indicator"

/** A row in the conversation: either a message or the date label above a day's messages. */
private sealed interface ChatItem {
    val key: String

    data class MessageItem(
        val message: Message,
        /** The oldest message of its group; gets extra space above it. */
        val startsGroup: Boolean,
        /** The newest message of its group; gets the bubble "tail". */
        val endsGroup: Boolean
    ) : ChatItem {
        override val key: String get() = message.id
    }

    data class DateHeaderItem(val anchorMessageId: String, val label: String) : ChatItem {
        override val key: String get() = "date_$anchorMessageId"
    }
}

private fun sameGroup(a: Message?, b: Message?): Boolean =
    a != null && b != null &&
        a.senderId == b.senderId &&
        abs(a.timestamp - b.timestamp) < GROUP_WINDOW_MILLIS &&
        epochDayOf(a.timestamp) == epochDayOf(b.timestamp)

/**
 * Builds the rows newest-first, which is the order a bottom-anchored list needs.
 * A date label is placed after the oldest message of each day, so it shows above that day.
 */
private fun buildChatItems(messages: List<Message>): List<ChatItem> {
    val items = ArrayList<ChatItem>(messages.size + 4)
    for (index in messages.indices.reversed()) {
        val message = messages[index]
        val older = messages.getOrNull(index - 1)
        val newer = messages.getOrNull(index + 1)

        items += ChatItem.MessageItem(
            message = message,
            startsGroup = !sameGroup(older, message),
            endsGroup = !sameGroup(message, newer)
        )

        if (older == null || epochDayOf(older.timestamp) != epochDayOf(message.timestamp)) {
            items += ChatItem.DateHeaderItem(message.id, DateTimeUtils.formatDateHeader(message.timestamp))
        }
    }
    return items
}

@Composable
fun ChatDetailScreen(
    onBackClick: () -> Unit,
    onProfileClick: (userId: String, chatId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChatDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(ChatDetailEvent.ScreenVisibilityChanged(true))
        onPauseOrDispose {
            viewModel.onEvent(ChatDetailEvent.ScreenVisibilityChanged(false))
        }
    }

    ChatDetailContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        onProfileClick = {
            if (uiState.otherUserId.isNotBlank()) onProfileClick(uiState.otherUserId, uiState.chatId)
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ChatDetailContent(
    uiState: ChatDetailUiState,
    onEvent: (ChatDetailEvent) -> Unit,
    onBackClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val hazeState = remember { HazeState() }

    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var viewedImage by remember { mutableStateOf<Message?>(null) }
    // Kept after closing so the photo can still be drawn while it animates back.
    var lastViewedImage by remember { mutableStateOf<Message?>(null) }
    var actionMessage by remember { mutableStateOf<Message?>(null) }
    var messageToDelete by remember { mutableStateOf<Message?>(null) }
    var highlightedMessageId by remember { mutableStateOf<String?>(null) }
    var topBarHeightPx by remember { mutableIntStateOf(0) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onEvent(ChatDetailEvent.ImageSelected(it)) }
    }

    val items = remember(uiState.messages) { buildChatItems(uiState.messages) }
    val showTyping = uiState.otherUserIsTyping && uiState.messages.isNotEmpty()

    // The list is bottom-anchored (index 0 is the newest message).
    val isAtBottom by remember { derivedStateOf { listState.firstVisibleItemIndex <= 1 } }
    val newestMessage = uiState.messages.lastOrNull()
    var lastSeenMessageId by remember { mutableStateOf<String?>(null) }

    // Follow new messages only when the user sent them or is already at the bottom,
    // so reading older messages is never interrupted.
    LaunchedEffect(newestMessage?.id) {
        if (newestMessage == null) return@LaunchedEffect
        val isOwn = newestMessage.senderId == uiState.currentUserId
        if (isOwn || listState.firstVisibleItemIndex <= 2) {
            listState.animateScrollToItem(0)
        }
    }
    LaunchedEffect(showTyping) {
        if (showTyping && listState.firstVisibleItemIndex <= 1) listState.animateScrollToItem(0)
    }
    LaunchedEffect(newestMessage?.id, isAtBottom) {
        if (isAtBottom) lastSeenMessageId = newestMessage?.id
    }
    val hasUnseenMessages = !isAtBottom && lastSeenMessageId != null &&
        newestMessage != null && newestMessage.id != lastSeenMessageId

    val nearOldestMessage by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            layout.totalItemsCount > 0 && lastVisible >= layout.totalItemsCount - 4
        }
    }
    LaunchedEffect(nearOldestMessage, uiState.hasMoreMessages, uiState.isLoadingMore, items.size) {
        if (nearOldestMessage && uiState.hasMoreMessages && !uiState.isLoadingMore) {
            onEvent(ChatDetailEvent.LoadMoreMessages)
        }
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let { message ->
            snackbarHostState.showSnackbar(message)
            onEvent(ChatDetailEvent.ErrorShown)
        }
    }

    LaunchedEffect(highlightedMessageId) {
        if (highlightedMessageId != null) {
            delay(1400)
            highlightedMessageId = null
        }
    }

    val copyMessage: (Message) -> Unit = { message ->
        context.getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText("LoopIn message", message.text))
        // Android 13+ shows its own "copied" confirmation.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            scope.launch { snackbarHostState.showSnackbar("Message copied") }
        }
    }

    val jumpToMessage: (String) -> Unit = { messageId ->
        val index = items.indexOfFirst { it is ChatItem.MessageItem && it.message.id == messageId }
        scope.launch {
            if (index < 0) {
                snackbarHostState.showSnackbar("That message isn't loaded yet. Scroll up to find it.")
            } else {
                listState.animateScrollToItem(index + if (showTyping) 1 else 0)
                highlightedMessageId = messageId
            }
        }
    }

    val callbacks = remember(items, showTyping) {
        MessageCallbacks(
            onImageClick = {
                lastViewedImage = it
                viewedImage = it
            },
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                actionMessage = it
            },
            onSwipeToReply = { onEvent(ChatDetailEvent.ReplyRequested(it)) },
            onQuoteClick = jumpToMessage,
            onReactionClick = { message, emoji -> onEvent(ChatDetailEvent.ReactionSelected(message, emoji)) }
        )
    }

    val topBarHeight = with(density) { topBarHeightPx.toDp() }

    SharedTransitionLayout(modifier = modifier.fillMaxSize().background(BgBase)) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    // Messages scroll underneath the top bar, which blurs them.
                    Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
                        when {
                            uiState.isLoading && uiState.messages.isEmpty() ->
                                Box(
                                    Modifier.fillMaxSize().padding(top = topBarHeight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = OrangePrimary)
                                }

                            uiState.messages.isEmpty() ->
                                EmptyConversation(uiState, Modifier.padding(top = topBarHeight))

                            else -> MessageList(
                                items = items,
                                uiState = uiState,
                                listState = listState,
                                showTyping = showTyping,
                                topPadding = topBarHeight,
                                highlightedMessageId = highlightedMessageId,
                                openPhotoId = viewedImage?.id,
                                sharedTransitionScope = this@SharedTransitionLayout,
                                callbacks = callbacks
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { topBarHeightPx = it.height }
                            .hazeEffect(
                                state = hazeState,
                                style = HazeStyle(
                                    backgroundColor = BgBase,
                                    tints = listOf(HazeTint(BgBase.copy(alpha = 0.72f))),
                                    blurRadius = 24.dp,
                                    noiseFactor = 0f
                                )
                            )
                            .statusBarsPadding()
                    ) {
                        ChatTopBar(
                            uiState = uiState,
                            onBackClick = onBackClick,
                            onProfileClick = onProfileClick,
                            onClearHistoryClick = { showClearHistoryDialog = true }
                        )
                        HorizontalDivider(color = DividerSubtle, thickness = 0.5.dp)
                        OfflineBanner(visible = uiState.isOffline)
                    }

                    JumpToBottomButton(
                        visible = !isAtBottom && uiState.messages.isNotEmpty(),
                        hasUnseenMessages = hasUnseenMessages,
                        onClick = { scope.launch { listState.animateScrollToItem(0) } },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 12.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    AnimatedVisibility(
                        visible = uiState.replyingTo != null && uiState.canSend,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        // Still drawn while it slides away, after the reply has been cleared.
                        var lastReply by remember { mutableStateOf(uiState.replyingTo) }
                        uiState.replyingTo?.let { lastReply = it }
                        lastReply?.let { reply ->
                            ReplyPreviewBar(
                                message = reply,
                                authorName = if (reply.senderId == uiState.currentUserId) {
                                    "yourself"
                                } else {
                                    uiState.otherUser?.displayName ?: "them"
                                },
                                onCancel = { onEvent(ChatDetailEvent.ReplyCancelled) }
                            )
                        }
                    }

                    if (uiState.isBlockedByMe || uiState.isBlockedByOther) {
                        BlockedBar(
                            isBlockedByMe = uiState.isBlockedByMe,
                            onUnblockClick = { onEvent(ChatDetailEvent.UnblockClicked) }
                        )
                    } else {
                        MessageInputBar(
                            text = uiState.messageText,
                            isPreparingImage = uiState.isPreparingImage,
                            enabled = uiState.canSend,
                            onTextChange = { onEvent(ChatDetailEvent.MessageTextChanged(it)) },
                            onSendClick = { onEvent(ChatDetailEvent.SendClicked) },
                            onAttachClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = 76.dp)
            )

            AnimatedVisibility(
                visible = viewedImage != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                lastViewedImage?.let { photo ->
                    PhotoViewer(
                        message = photo,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this,
                        onDismiss = { viewedImage = null }
                    )
                }
            }
        }
    }

    actionMessage?.let { message ->
        MessageActionsSheet(
            message = message,
            currentUserId = uiState.currentUserId,
            canReact = uiState.canSend && !message.isPending,
            onReaction = { emoji ->
                actionMessage = null
                onEvent(ChatDetailEvent.ReactionSelected(message, emoji))
            },
            onReply = {
                actionMessage = null
                onEvent(ChatDetailEvent.ReplyRequested(message))
            },
            onCopy = {
                actionMessage = null
                copyMessage(message)
            },
            onDeleteForEveryone = {
                actionMessage = null
                messageToDelete = message
            },
            onDismiss = { actionMessage = null }
        )
    }

    messageToDelete?.let { message ->
        ConfirmDialog(
            title = "Delete for everyone?",
            text = "This message will be removed for you and for the other person. This can't be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                onEvent(ChatDetailEvent.DeleteForEveryoneConfirmed(message))
                messageToDelete = null
            },
            onDismiss = { messageToDelete = null }
        )
    }

    if (showClearHistoryDialog) {
        ConfirmDialog(
            title = "Clear chat history?",
            text = "Messages are removed only for you. The other person keeps their copy.",
            confirmLabel = "Clear",
            onConfirm = {
                onEvent(ChatDetailEvent.ClearHistoryClicked)
                showClearHistoryDialog = false
            },
            onDismiss = { showClearHistoryDialog = false }
        )
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface2,
        title = { Text(text = title, color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = { Text(text = text, color = TextSecondary, fontSize = 14.sp, lineHeight = 20.sp) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = Error, contentColor = Color.Black)
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

// ── Top bar ─────────────────────────────────────────────────────────────────────────

@Composable
private fun ChatTopBar(
    uiState: ChatDetailUiState,
    onBackClick: () -> Unit,
    onProfileClick: () -> Unit,
    onClearHistoryClick: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val user = uiState.otherUser

    val title = when {
        !uiState.isOtherUserLoaded -> ""
        user == null -> "LoopIn user"
        else -> user.displayName
    }
    val lastSeenText = remember(user?.lastSeen, uiState.otherUserIsOnline) {
        DateTimeUtils.formatLastSeen(user?.lastSeen ?: 0L)
    }
    val status = when {
        uiState.otherUserIsTyping -> "typing…"
        !uiState.isOtherUserLoaded || user == null -> ""
        uiState.otherUserIsOnline -> "Online"
        else -> lastSeenText
    }
    val statusColor by animateColorAsState(
        targetValue = if (uiState.otherUserIsTyping || uiState.otherUserIsOnline) Success else TextSecondary,
        label = "statusColor"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClickLabel = "View profile", role = Role.Button, onClick = onProfileClick)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InitialsAvatar(
                name = user?.name.orEmpty().ifBlank { user?.username.orEmpty() },
                size = 40.dp,
                isOnline = if (uiState.isOtherUserLoaded && user != null) uiState.otherUserIsOnline else null,
                uid = uiState.otherUserId,
                photoVersion = user?.photoVersion ?: 0L,
                modifier = Modifier.sharedNavElement(avatarSharedKey(uiState.otherUserId))
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AnimatedVisibility(visible = status.isNotEmpty()) {
                    Text(
                        text = status,
                        color = statusColor,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = TextPrimary)
            }
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                containerColor = Surface2
            ) {
                DropdownMenuItem(
                    text = { Text("View profile", color = TextPrimary) },
                    onClick = {
                        showMenu = false
                        onProfileClick()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Clear chat history", color = TextPrimary) },
                    onClick = {
                        showMenu = false
                        onClearHistoryClick()
                    }
                )
            }
        }
    }
}

// ── Messages ────────────────────────────────────────────────────────────────────────

@Composable
private fun EmptyConversation(uiState: ChatDetailUiState, modifier: Modifier = Modifier) {
    val firstName = uiState.otherUser?.name?.trim()?.substringBefore(' ').orEmpty()
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FloatingEmoji("\uD83D\uDC4B")
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (firstName.isNotEmpty()) "Say hi to $firstName" else "Say hi",
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "This is the start of your conversation.",
            color = TextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun MessageList(
    items: List<ChatItem>,
    uiState: ChatDetailUiState,
    listState: LazyListState,
    showTyping: Boolean,
    topPadding: Dp,
    highlightedMessageId: String?,
    openPhotoId: String?,
    sharedTransitionScope: SharedTransitionScope,
    callbacks: MessageCallbacks
) {
    val otherUserName = uiState.otherUser?.name?.trim()?.substringBefore(' ')
        ?.ifBlank { null } ?: uiState.otherUser?.displayName ?: "Them"

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        reverseLayout = true,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topPadding + 10.dp, bottom = 10.dp)
    ) {
        if (showTyping) {
            item(key = TYPING_ITEM_KEY, contentType = "typing") {
                TypingBubble(modifier = Modifier.animateItem())
            }
        }
        items(
            items = items,
            key = { it.key },
            contentType = { it::class }
        ) { item ->
            when (item) {
                is ChatItem.MessageItem -> {
                    val message = item.message
                    val isOwn = message.senderId == uiState.currentUserId
                    MessageBubble(
                        message = message,
                        isOwnMessage = isOwn,
                        isRead = isOwn && !message.isPending &&
                            message.timestamp <= uiState.otherUserLastReadAt,
                        startsGroup = item.startsGroup,
                        endsGroup = item.endsGroup,
                        currentUserId = uiState.currentUserId,
                        otherUserName = otherUserName,
                        isHighlighted = message.id == highlightedMessageId,
                        isPhotoOpen = message.id == openPhotoId,
                        canReply = uiState.canSend,
                        sharedTransitionScope = sharedTransitionScope,
                        callbacks = callbacks,
                        modifier = Modifier.animateItem()
                    )
                }
                is ChatItem.DateHeaderItem -> DateHeader(date = item.label, modifier = Modifier.animateItem())
            }
        }
        if (uiState.isLoadingMore) {
            item(key = "loading_more", contentType = "loading") {
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = OrangePrimary,
                        strokeWidth = 2.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun JumpToBottomButton(
    visible: Boolean,
    hasUnseenMessages: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut()
    ) {
        Box {
            Surface(
                onClick = onClick,
                shape = CircleShape,
                color = Surface3,
                shadowElevation = 4.dp,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (hasUnseenMessages) {
                            "New messages, jump to latest"
                        } else {
                            "Jump to latest"
                        },
                        tint = TextPrimary
                    )
                }
            }
            if (hasUnseenMessages) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(OrangePrimary)
                )
            }
        }
    }
}

// ── Input ───────────────────────────────────────────────────────────────────────────

@Composable
private fun ReplyPreviewBar(message: Message, authorName: String, onCancel: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 4.dp, top = 8.dp)
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(3.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(OrangePrimary)
        )
        Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 2.dp)) {
            Text(
                text = "Replying to $authorName",
                color = OrangePrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = message.snippet(),
                color = TextSecondary,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onCancel) {
            Icon(Icons.Filled.Close, contentDescription = "Cancel reply", tint = TextSecondary)
        }
    }
}

@Composable
private fun BlockedBar(isBlockedByMe: Boolean, onUnblockClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isBlockedByMe) "You blocked this person." else "You can't send messages in this chat.",
            color = TextSecondary,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        if (isBlockedByMe) {
            TextButton(onClick = onUnblockClick) {
                Text("Unblock", color = OrangePrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MessageInputBar(
    text: String,
    isPreparingImage: Boolean,
    enabled: Boolean,
    onTextChange: (String) -> Unit,
    onSendClick: () -> Unit,
    onAttachClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        IconButton(
            onClick = onAttachClick,
            enabled = enabled && !isPreparingImage,
            modifier = Modifier.padding(bottom = 4.dp)
        ) {
            if (isPreparingImage) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = OrangePrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(Icons.Outlined.Image, contentDescription = "Send a photo", tint = TextSecondary)
            }
        }

        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            modifier = Modifier.weight(1f),
            enabled = enabled,
            placeholder = { Text("Message", color = TextSecondary) },
            shape = RoundedCornerShape(24.dp),
            maxLines = 5,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Surface2,
                unfocusedContainerColor = Surface2,
                disabledContainerColor = Surface2,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = OrangePrimary
            )
        )
        Spacer(Modifier.width(8.dp))

        val canSend = enabled && text.isNotBlank()
        val sendBackground by animateColorAsState(
            targetValue = if (canSend) OrangePrimary else Surface2,
            label = "sendBackground"
        )
        Box(
            modifier = Modifier
                .padding(bottom = 4.dp)
                .size(48.dp)
                .clip(CircleShape)
                .background(sendBackground)
                .clickable(enabled = canSend, role = Role.Button, onClick = onSendClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Send,
                contentDescription = "Send",
                tint = if (canSend) Color.White else TextSecondary
            )
        }
    }
}
