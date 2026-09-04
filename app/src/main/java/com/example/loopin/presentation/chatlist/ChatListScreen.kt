package com.example.loopin.presentation.chatlist

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.loopin.core.util.DateTimeUtils
import com.example.loopin.ui.components.AppTextField
import com.example.loopin.ui.components.InitialsAvatar
import com.example.loopin.ui.components.PrimaryButton
import com.example.loopin.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ChatListScreen(
    onChatClick: (String) -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChatListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        launch {
            viewModel.navigateToChat.collect { chatId -> onChatClick(chatId) }
        }
        launch {
            viewModel.navigateToProfile.collect { onProfileClick() }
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
                        .clickable {
                            onEvent(ChatListEvent.ProfileClicked)
                            onProfileClick()
                        }
                ) {
                    InitialsAvatar(
                        name = uiState.currentUser?.name.orEmpty().ifBlank { "User" },
                        size = 44.dp
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Search bar
            AppTextField(
                value = uiState.searchQuery,
                onValueChange = { onEvent(ChatListEvent.SearchQueryChanged(it)) },
                placeholder = "Search conversations...",
                shape = CircleShape,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = OrangePrimary.copy(alpha = 0.3f),
                leadingIcon = {
                    Text(
                        text = "🔍",
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                        fontSize = 16.sp
                    )
                }
            )

            Spacer(Modifier.height(16.dp))

            if (uiState.isLoading && uiState.items.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = OrangePrimary)
                }
            } else if (uiState.filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (uiState.searchQuery.isNotBlank()) "No matching chats" else "No chats yet — tap + to start one",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(
                        items = uiState.filteredItems,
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
                                        currentUserId = uiState.currentUser?.uid.orEmpty(),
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

        FloatingActionButton(
            onClick = { onEvent(ChatListEvent.NewChatClicked) },
            containerColor = OrangePrimary,
            contentColor = TextPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "New Chat"
            )
        }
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
                    text = "Delete this chat? This only removes the message history for you.",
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
                        text = "Enter the username of the user you want to chat with:",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = uiState.newChatUsername,
                        onValueChange = { input ->
                            val clean = if (input.startsWith("@")) input.substring(1) else input
                            onEvent(ChatListEvent.NewChatUsernameChanged(clean))
                        },
                        placeholder = "@username",
                        label = "Username"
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
                    isLoading = uiState.isStartingChat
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
            item.otherUser?.email.orEmpty().ifBlank { "User" }
        }
    }
    val otherUid = item.chat.otherParticipant(currentUserId)
    
    var isTyping by remember { mutableStateOf(item.chat.isTyping(otherUid)) }
    
    LaunchedEffect(item.chat.typingUsers) {
        while (true) {
            isTyping = item.chat.isTyping(otherUid)
            if (!isTyping) break
            delay(1000)
        }
    }

    val lastMessageText = formatLastMessage(item.chat, currentUserId)
    val userClearedAt = item.chat.clearedAtFor(currentUserId)
    val displayUnreadCount = if (userClearedAt > 0L && item.chat.lastMessageTimestamp <= userClearedAt) 0 else item.unreadCount
    val timestamp = DateTimeUtils.formatChatTimestamp(item.chat.lastMessageTimestamp)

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
            isOnline = item.otherUser?.isOnline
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

            Text(
                text = if (isTyping) "typing..." else lastMessageText,
                color = if (isTyping) Success else TextSecondary,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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

            if (displayUnreadCount > 0) {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(OrangePrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (displayUnreadCount > 99) "99" else displayUnreadCount.toString(),
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun formatLastMessage(
    chat: com.example.loopin.domain.model.Chat,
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
