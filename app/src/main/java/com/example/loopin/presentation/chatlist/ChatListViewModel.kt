package com.example.loopin.presentation.chatlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.Chat
import com.example.loopin.domain.model.User
import com.example.loopin.domain.repository.AuthRepository
import com.example.loopin.domain.repository.ChatRepository
import com.example.loopin.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

private data class ChatsWithUsers(
    val items: List<ChatListItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ChatListViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatListUiState())
    val uiState = _uiState.asStateFlow()

    private val _navigateToChat = MutableSharedFlow<String>()
    val navigateToChat = _navigateToChat.asSharedFlow()

    private val _navigateToProfile = MutableSharedFlow<Unit>()
    val navigateToProfile = _navigateToProfile.asSharedFlow()

    private val currentUserId: String
        get() = authRepository.getCurrentUser()?.uid ?: ""

    init {
        loadChats()
        observeCurrentUser()
    }

    private fun observeCurrentUser() {
        viewModelScope.launch {
            userRepository.observeUser(currentUserId).collect { user ->
                _uiState.value = _uiState.value.copy(currentUser = user)
            }
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun loadChats() {
        viewModelScope.launch {
            chatRepository.getChats(currentUserId)
                .map { result ->
                    if (result is Result.Success<*>) {
                        @Suppress("UNCHECKED_CAST")
                        val chats = result.data as List<Chat>
                        chats.filter { chat ->
                            val hiddenAt = chat.hiddenAtFor(currentUserId)
                            hiddenAt == 0L || chat.lastMessageTimestamp > hiddenAt
                        }
                    } else result
                }
                .distinctUntilChanged()
                .flatMapLatest { result ->
                    when (result) {
                        is Result.Loading -> flowOf(ChatsWithUsers(isLoading = true))
                        is Result.Error -> flowOf(
                            ChatsWithUsers(error = result.exception.message ?: "Something went wrong")
                        )
                        else -> {
                            @Suppress("UNCHECKED_CAST")
                            val visibleChats = result as List<Chat>
                            if (visibleChats.isEmpty()) {
                                flowOf(ChatsWithUsers(items = emptyList()))
                            } else {
                                val perChatFlows = visibleChats.map { chat ->
                                    val otherUid = chat.otherParticipant(currentUserId)
                                    userRepository.observeUser(otherUid)
                                        .map { user ->
                                            ChatListItem(
                                                chat = chat,
                                                otherUser = user,
                                                unreadCount = chat.unreadFor(currentUserId)
                                            )
                                        }
                                }
                                combine(perChatFlows) { itemsArray ->
                                    ChatsWithUsers(
                                        items = itemsArray.toList()
                                            .sortedByDescending { it.chat.lastMessageTimestamp }
                                    )
                                }
                            }
                        }
                    }
                }
                .collect { combined ->
                    _uiState.value = _uiState.value.copy(
                        items = combined.items,
                        isLoading = combined.isLoading,
                        error = combined.error
                    )
                }
        }
    }

    fun onEvent(event: ChatListEvent) {
        when (event) {
            is ChatListEvent.ChatClicked -> { /* navigation handled by the screen directly */ }
            is ChatListEvent.NewChatClicked ->
                _uiState.value = _uiState.value.copy(showNewChatDialog = true, newChatError = null)
            is ChatListEvent.NewChatUsernameChanged ->
                _uiState.value = _uiState.value.copy(newChatUsername = event.username, newChatError = null)
            is ChatListEvent.DismissNewChatDialog ->
                _uiState.value = _uiState.value.copy(
                    showNewChatDialog = false,
                    newChatUsername = "",
                    newChatError = null
                )
            is ChatListEvent.StartChatConfirmed -> startChat()
            is ChatListEvent.SearchQueryChanged ->
                _uiState.value = _uiState.value.copy(searchQuery = event.query)
            is ChatListEvent.ProfileClicked ->
                viewModelScope.launch { _navigateToProfile.emit(Unit) }
            is ChatListEvent.DeleteChatSwiped -> deleteChat(event.chatId)
        }
    }

    private fun deleteChat(chatId: String) {
        if (chatId.isBlank() || currentUserId.isBlank()) return
        viewModelScope.launch {
            chatRepository.clearChatForUser(chatId, currentUserId)
            chatRepository.hideChatForUser(chatId, currentUserId)
        }
    }

    private fun startChat() {
        val username = _uiState.value.newChatUsername.trim()
        if (username.isEmpty()) {
            _uiState.value = _uiState.value.copy(newChatError = "Enter a username")
            return
        }
        if (username.equals(_uiState.value.currentUser?.username, ignoreCase = true)) {
            _uiState.value = _uiState.value.copy(newChatError = "That's your own username")
            return
        }

        _uiState.value = _uiState.value.copy(isStartingChat = true, newChatError = null)
        viewModelScope.launch {
            when (val userResult = userRepository.findUserByUsername(username)) {
                is Result.Success<*> -> {
                    val otherUser = userResult.data as User?
                    if (otherUser == null) {
                        _uiState.value = _uiState.value.copy(
                            isStartingChat = false,
                            newChatError = "No LoopIn user found with that username"
                        )
                        return@launch
                    }
                    when (val chatResult = chatRepository.getOrCreateChat(currentUserId, otherUser.uid)) {
                        is Result.Success<*> -> {
                            _uiState.value = _uiState.value.copy(
                                isStartingChat = false,
                                showNewChatDialog = false,
                                newChatUsername = ""
                            )
                            _navigateToChat.emit(chatResult.data as String)
                        }
                        is Result.Error -> _uiState.value = _uiState.value.copy(
                            isStartingChat = false,
                            newChatError = chatResult.exception.message
                        )
                        else -> {}
                    }
                }
                is Result.Error -> _uiState.value = _uiState.value.copy(
                    isStartingChat = false,
                    newChatError = userResult.exception.message
                )
                else -> {}
            }
        }
    }
}