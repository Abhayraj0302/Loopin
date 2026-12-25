package com.example.loopin.presentation.chatlist

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.graphics.graphicsLayer
import com.example.loopin.ui.components.FloatingEmoji
import com.example.loopin.ui.components.TypingDots
import com.example.loopin.ui.components.avatarSharedKey
import com.example.loopin.ui.components.sharedNavElement
import com.example.loopin.ui.components.shimmer
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.core.content.ContextCompat
import com.example.loopin.ui.components.OfflineBanner
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.tooling.preview.Preview
import com.example.loopin.core.util.DateTimeUtils
import com.example.loopin.domain.model.Chat
import com.example.loopin.domain.model.User
import com.example.loopin.ui.components.AppTextField
import com.example.loopin.ui.components.InitialsAvatar
import com.example.loopin.ui.components.PrimaryButton
import com.example.loopin.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun ChatListScreen(
    onChatClick: (String) -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChatListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.navigateToChat.collect { chatId -> onChatClick(chatId) }
    }

    // Asked here, once signed in, rather than on the login screen before the app has
    // shown what the notifications would be for.
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    ChatListContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onChatClick = onChatClick,
        onProfileClick = onProfileClick,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatListContent(
    uiState: ChatListUiState,
    onEvent: (ChatListEvent) -> Unit,
    onChatClick: (String) -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var chatToDelete by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    val filteredItems = remember(uiState.items, uiState.searchQuery) { uiState.filteredItems }

    LaunchedEffect(uiState.error) {
        uiState.error?.let { message ->
            snackbarHostState.showSnackbar(message)
            onEvent(ChatListEvent.ErrorShown)
        }
    }

    Box(modifier = modifier.fillMaxSize().background(BgBase)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Chats",
                    color = TextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClickLabel = "Open profile", role = Role.Button, onClick = onProfileClick)
                ) {
                    InitialsAvatar(
                        name = uiState.currentUser?.name.orEmpty().ifBlank { "User" },
                        size = 44.dp,
                        uid = uiState.currentUserId,
                        photoVersion = uiState.currentUser?.photoVersion ?: 0L,
                        modifier = Modifier.sharedNavElement(avatarSharedKey(uiState.currentUserId))
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Search bar
            AppTextField(
                value = uiState.searchQuery,
                onValueChange = { onEvent(ChatListEvent.SearchQueryChanged(it)) },
                placeholder = "Search chats",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                trailingIcon = if (uiState.searchQuery.isEmpty()) {
                    null
                } else {
                    {
                        IconButton(onClick = { onEvent(ChatListEvent.SearchQueryChanged("")) }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search", tint = TextSecondary)
                        }
                    }
                },
                shape = CircleShape,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = OrangePrimary.copy(alpha = 0.3f),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            )

            Spacer(Modifier.height(12.dp))
            OfflineBanner(
                visible = uiState.isOffline,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.height(4.dp))

            if (uiState.isLoading && uiState.items.isEmpty()) {
                ChatListSkeleton()
            } else if (uiState.loadError != null && uiState.items.isEmpty()) {
                EmptyState(
                    emoji = "\u26A0\uFE0F",
                    title = "Couldn't load your chats",
                    message = "Check your connection. They'll appear here as soon as you're back online."
                )
            } else if (filteredItems.isEmpty()) {
                if (uiState.searchQuery.isNotBlank()) {
                    EmptyState(
                        emoji = "\uD83D\uDD0D",
                        title = "No matching chats",
                        message = "Try a different name or @username."
                    )
                } else {
                    EmptyState(
                        emoji = "\uD83D\uDCAC",
                        title = "No chats yet",
                        message = "Tap + and enter a friend's @username to start your first conversation."
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(
                        items = filteredItems,
                        key = { it.chat.id }
                    ) { item ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    chatToDelete = item.chat.id
                                    false
                                } else {
                                    false
                                }
                            }
                        )

                        SwipeToDismissBox(
                            state = dismissState,
                            modifier = Modifier.animateItem(),
                            enableDismissFromStartToEnd = false,
                            backgroundContent = {
                                val isDeleting = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(if (isDeleting) Error else Color.Transparent)
                                        .padding(horizontal = 20.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = Color.White
                                    )
                                }
                            },
                            content = {
                                Column(modifier = Modifier.background(BgBase)) {
                                    ChatRow(
                                        item = item,
                                        currentUserId = uiState.currentUserId,
                                        onClick = { onChatClick(item.chat.id) }
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                        color = DividerSubtle,
                                        thickness = 0.5.dp
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }

        // Shows its label at the top of the list and shrinks to an icon once scrolling starts.
        ExtendedFloatingActionButton(
            onClick = { onEvent(ChatListEvent.NewChatClicked) },
            expanded = fabExpanded,
            icon = { Icon(imageVector = Icons.Default.Add, contentDescription = null) },
            text = { Text("New chat", fontWeight = FontWeight.Bold) },
            containerColor = OrangePrimary,
            contentColor = TextPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(20.dp)
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 88.dp)
        )
    }

    if (chatToDelete != null) {
        AlertDialog(
            onDismissRequest = { chatToDelete = null },
            containerColor = Surface2,
            title = {
                Text(
                    text = "Delete Chat",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "The chat and its messages are removed only for you. The other person keeps their copy.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        chatToDelete?.let { onEvent(ChatListEvent.DeleteChatSwiped(it)) }
                        chatToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Error)
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { chatToDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (uiState.showNewChatDialog) {
        AlertDialog(
            onDismissRequest = { onEvent(ChatListEvent.DismissNewChatDialog) },
            containerColor = Surface2,
            title = {
                Text(
                    text = "Start a chat",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "Enter the @username of the person you want to chat with.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = uiState.newChatUsername,
                        onValueChange = { input ->
                            onEvent(ChatListEvent.NewChatUsernameChanged(input.trim().removePrefix("@")))
                        },
                        placeholder = "username",
                        label = "Username",
                        containerColor = BgBase,
                        leadingIcon = { Text("@", color = TextSecondary, fontSize = 16.sp) },
                        isError = !uiState.newChatError.isNullOrBlank(),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                            keyboardType = KeyboardType.Ascii,
                            imeAction = ImeAction.Go
                        ),
                        keyboardActions = KeyboardActions(
                            onGo = { onEvent(ChatListEvent.StartChatConfirmed) }
                        )
                    )
                    if (!uiState.newChatError.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = uiState.newChatError,
                            color = Error,
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                PrimaryButton(
                    text = "Start Chat",
                    onClick = { onEvent(ChatListEvent.StartChatConfirmed) },
                    isLoading = uiState.isStartingChat,
                    enabled = uiState.newChatUsername.isNotBlank()
                )
            },
            dismissButton = {
                TextButton(onClick = { onEvent(ChatListEvent.DismissNewChatDialog) }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ChatRow(
    item: ChatListItem,
    currentUserId: String,
    onClick: () -> Unit
) {
    val displayName = item.otherUser?.name.orEmpty().ifBlank {
        item.otherUser?.username?.let { "@$it" }.orEmpty().ifBlank {
            "User"
        }
    }
    val otherUid = item.chat.otherParticipant(currentUserId)
    
    // Shown for a few seconds after each typing update and timed on this device,
    // so it doesn't rely on both phones' clocks agreeing.
    val typingAt = item.chat.typingAt(otherUid)
    var isTyping by remember { mutableStateOf(false) }

    LaunchedEffect(typingAt) {
        if (typingAt != null && abs(System.currentTimeMillis() - typingAt) < 60_000L) {
            isTyping = true
            delay(6_000L)
        }
        isTyping = false
    }

    val lastMessageText = formatLastMessage(item.chat, currentUserId)
    val userClearedAt = item.chat.clearedAtFor(currentUserId)
    val displayUnreadCount = if (userClearedAt > 0L && item.chat.lastMessageTimestamp <= userClearedAt) 0 else item.unreadCount
    val timestamp = remember(item.chat.lastMessageTimestamp) {
        DateTimeUtils.formatChatTimestamp(item.chat.lastMessageTimestamp)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InitialsAvatar(
            name = displayName,
            size = 52.dp,
            isOnline = item.isOnline,
            uid = otherUid,
            photoVersion = item.otherUser?.photoVersion ?: 0L,
            modifier = Modifier.sharedNavElement(avatarSharedKey(otherUid))
        )

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(4.dp))

            // The preview swaps to animated dots while the other person is typing.
            Crossfade(targetState = isTyping, label = "preview") { typing ->
                if (typing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TypingDots(color = Success, dotSize = 5.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("typing", color = Success, fontSize = 14.sp)
                    }
                } else {
                    Text(
                        text = lastMessageText,
                        color = if (displayUnreadCount > 0) TextPrimary else TextSecondary,
                        fontWeight = if (displayUnreadCount > 0) FontWeight.Medium else FontWeight.Normal,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.width(8.dp))

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = timestamp,
                color = if (displayUnreadCount > 0) OrangePrimary else TextSecondary,
                fontSize = 12.sp,
                fontWeight = if (displayUnreadCount > 0) FontWeight.Bold else FontWeight.Normal
            )

            // The badge pops in, and the number rolls when another message arrives.
            AnimatedVisibility(
                visible = displayUnreadCount > 0,
                enter = scaleIn(spring(dampingRatio = 0.5f, stiffness = 400f)) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                        .clip(CircleShape)
                        .background(OrangePrimary)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = displayUnreadCount,
                        transitionSpec = {
                            (slideInVertically { it } + fadeIn()) togetherWith
                                (slideOutVertically { -it } + fadeOut())
                        },
                        label = "unreadCount"
                    ) { count ->
                        Text(
                            // 0 only shows for an instant, while the badge is fading out.
                            text = if (count > 99) "99+" else count.coerceAtLeast(1).toString(),
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/** Placeholder rows, shaped like chats, shown while the list loads. */
@Composable
private fun ChatListSkeleton() {
    Column(modifier = Modifier.fillMaxSize()) {
        repeat(7) { index ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp, horizontal = 4.dp)
                    .graphicsLayer { alpha = 1f - index * 0.12f },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(52.dp).clip(CircleShape).shimmer())
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        Modifier
                            .fillMaxWidth(if (index % 2 == 0) 0.45f else 0.6f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .shimmer()
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .fillMaxWidth(if (index % 2 == 0) 0.8f else 0.65f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .shimmer()
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyState(emoji: String, title: String, message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(bottom = 80.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FloatingEmoji(emoji)
        Spacer(Modifier.height(16.dp))
        Text(title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            message,
            color = TextSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center
        )
    }
}

private fun formatLastMessage(
    chat: Chat,
    currentUserId: String
): String {
    if (chat.lastMessage.isBlank()) return "No messages yet"

    val userClearedAt = chat.clearedAtFor(currentUserId)
    if (userClearedAt > 0L && chat.lastMessageTimestamp <= userClearedAt) {
        return "No messages yet"
    }

    val senderId = chat.lastMessageSenderId
    val prefix = if (senderId == currentUserId) "You: " else ""
    return "$prefix${chat.lastMessage}"
}

@Preview(showBackground = true)
@Composable
private fun ChatListScreenPreview() {
    LoopInTheme {
        ChatListContent(
            uiState = ChatListUiState(
                currentUserId = "user1",
                currentUser = User(
                    uid = "user1",
                    name = "John Doe",
                    username = "johndoe",
                    email = "john@example.com"
                ),
                items = listOf(
                    ChatListItem(
                        chat = Chat(
                            id = "chat1",
                            participants = listOf("user1", "user2"),
                            lastMessage = "See you tomorrow!",
                            lastMessageTimestamp = System.currentTimeMillis() - 3600000,
                            lastMessageSenderId = "user2"
                        ),
                        otherUser = User(
                            uid = "user2",
                            name = "Alice Smith",
                            username = "alice",
                            email = "alice@example.com"
                        ),
                        unreadCount = 2,
                        isOnline = true
                    ),
                    ChatListItem(
                        chat = Chat(
                            id = "chat2",
                            participants = listOf("user1", "user3"),
                            lastMessage = "Hey, how's it going?",
                            lastMessageTimestamp = System.currentTimeMillis() - 86400000,
                            lastMessageSenderId = "user1"
                        ),
                        otherUser = User(
                            uid = "user3",
                            name = "Bob Johnson",
                            username = "bobj",
                            email = "bob@example.com"
                        ),
                        unreadCount = 0,
                        isOnline = false
                    )
                )
            ),
            onEvent = {},
            onChatClick = {},
            onProfileClick = {}
        )
    }
}
