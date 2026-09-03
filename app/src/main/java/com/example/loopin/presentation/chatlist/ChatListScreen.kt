package com.example.loopin.presentation.chatlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.loopin.domain.model.Chat
import com.example.loopin.ui.components.AppTextField
import com.example.loopin.ui.components.PrimaryButton
import com.example.loopin.ui.theme.*

@Composable
fun ChatListScreen(
    onChatClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChatListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.navigateToChat.collect { chatId -> onChatClick(chatId) }
    }

    ChatListContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onChatClick = onChatClick
    )
}

@Composable
private fun ChatListContent(
    uiState: ChatListUiState,
    onEvent: (ChatListEvent) -> Unit,
    onChatClick: (String) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(BgBase)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            Text("Chats", color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(20.dp))

            if (uiState.chats.isEmpty() && !uiState.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No chats yet — tap + to start one", color = TextSecondary, fontSize = 14.sp)
                }
            } else {
                LazyColumn {
                    items(uiState.chats, key = { it.id }) { chat ->
                        ChatRow(chat = chat, onClick = { onChatClick(chat.id) })
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { onEvent(ChatListEvent.NewChatClicked) },
            containerColor = OrangePrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) {
            Text("+", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
    }

    if (uiState.showNewChatDialog) {
        AlertDialog(
            onDismissRequest = { onEvent(ChatListEvent.DismissNewChatDialog) },
            containerColor = Surface2,
            title = { Text("Start a chat", color = TextPrimary) },
            text = {
                Column {
                    Text(
                        "Enter the other user's UID (temporary — until contacts are added)",
                        color = TextSecondary, fontSize = 12.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = uiState.newChatUid,
                        onValueChange = { onEvent(ChatListEvent.NewChatUidChanged(it)) },
                        placeholder = "Other user's UID",
                        label = "UID"
                    )
                }
            },
            confirmButton = {
                PrimaryButton(
                    text = "Start Chat",
                    onClick = { onEvent(ChatListEvent.StartChatConfirmed) },
                    isLoading = false
                )
            },
            dismissButton = {
                Text(
                    "Cancel", color = TextSecondary,
                    modifier = Modifier.padding(8.dp)
                )
            }
        )
    }
}

@Composable
private fun ChatRow(chat: Chat, onClick: () -> Unit) {
    val otherLabel = "User ${chat.participants.firstOrNull { it.isNotBlank() }?.takeLast(6) ?: "?"}"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(48.dp).clip(CircleShape).background(Surface2),
            contentAlignment = Alignment.Center
        ) {
            Text(otherLabel.takeLast(2).uppercase(), color = OrangePrimary, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).clickableRow(onClick)) {
            Text(otherLabel, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(
                chat.lastMessage.ifBlank { "No messages yet" },
                color = TextSecondary, fontSize = 13.sp, maxLines = 1
            )
        }
    }
}

private fun Modifier.clickableRow(onClick: () -> Unit): Modifier =
    this.then(Modifier)