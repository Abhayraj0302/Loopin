package com.example.loopin.presentation.chatlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.core.common.DispatcherProvider
import com.example.loopin.core.common.Result
import com.example.loopin.core.util.tickerFlow
import com.example.loopin.data.connectivity.ConnectivityObserver
import com.example.loopin.domain.model.Chat
import com.example.loopin.domain.model.User
import com.example.loopin.domain.repository.AuthRepository
import com.example.loopin.domain.repository.ChatRepository
import com.example.loopin.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val PRESENCE_REFRESH_MILLIS = 30_000L

@HiltViewModel
class ChatListViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val dispatcherProvider: DispatcherProvider,
    connectivityObserver: ConnectivityObserver
) : ViewModel() {


    private val _navigateToChat = MutableSharedFlow<String>()
    val navigateToChat = _navigateToChat.asSharedFlow()

    private val currentUserId: String = authRepository.getCurrentUser()?.uid.orEmpty()

    private val _uiState = MutableStateFlow(ChatListUiState(currentUserId = currentUserId))
    val uiState = _uiState.asStateFlow()

    /** Chats that should be listed; null until the first snapshot arrives. */
    private val visibleChats = MutableStateFlow<List<Chat>?>(null)

    init {
        observeChats()
        observeItems()
        observeCurrentUser()
        viewModelScope.launch {
            connectivityObserver.isOnline.collect { online ->
                _uiState.update { it.copy(isOffline = !online) }
            }
        }
    }

    private fun observeCurrentUser() {
        viewModelScope.launch {
            userRepository.observeUser(currentUserId).collect { user ->
                _uiState.update { it.copy(currentUser = user) }
            }
        }
    }

    private fun observeChats() {
        viewModelScope.launch {
            chatRepository.getChats(currentUserId).collect { result ->
                when (result) {
                    is Result.Loading -> Unit
                    is Result.Success -> {
                        visibleChats.value = result.data.filter { chat ->
                            val hiddenAt = chat.hiddenAtFor(currentUserId)
                            // A chat nobody has written in yet isn't listed: it would show up
                            // for the other person before they had received anything.
                            chat.lastMessage.isNotBlank() &&
                                (hiddenAt == 0L || chat.lastMessageTimestamp > hiddenAt)
                        }
                        _uiState.update { it.copy(loadError = null) }
                    }
                    is Result.Error -> _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadError = "Couldn't load your chats. Check your connection and try again."
                        )
                    }
                }
            }
        }
    }

    /**
     * Joins chats with the people in them. User listeners are keyed on the *set* of people,
     * so they are only re-created when a chat is added or removed — not every time a chat
     * document changes (new message, typing, read state).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeItems() {
        val chats = visibleChats.filterNotNull()

        val users: Flow<Map<String, User?>> = chats
            .map { list ->
                list.map { it.otherParticipant(currentUserId) }.filter { it.isNotBlank() }.toSet()
            }
            .distinctUntilChanged()
            .flatMapLatest { uids ->
                if (uids.isEmpty()) {
                    flowOf(emptyMap())
                } else {
                    combine(
                        uids.map { uid -> userRepository.observeUser(uid).map { uid to it } }
                    ) { pairs -> pairs.toMap() }
                }
            }

        viewModelScope.launch {
            combine(chats, users, tickerFlow(PRESENCE_REFRESH_MILLIS)) { chatList, userMap, now ->
                chatList
                    .map { chat ->
                        val user = userMap[chat.otherParticipant(currentUserId)]
                        ChatListItem(
                            chat = chat,
                            otherUser = user,
                            unreadCount = chat.unreadFor(currentUserId),
                            isOnline = user?.isActive(now) == true
                        )
                    }
                    .sortedByDescending { it.chat.lastMessageTimestamp }
            }
                .flowOn(dispatcherProvider.default)
                .collect { items ->
                    _uiState.update { it.copy(items = items, isLoading = false) }
                }
        }
    }

    fun onEvent(event: ChatListEvent) {
        when (event) {
            is ChatListEvent.NewChatClicked ->
                _uiState.update { it.copy(showNewChatDialog = true, newChatError = null) }
            is ChatListEvent.NewChatUsernameChanged ->
                _uiState.update { it.copy(newChatUsername = event.username, newChatError = null) }
            is ChatListEvent.DismissNewChatDialog ->
                _uiState.update {
                    it.copy(showNewChatDialog = false, newChatUsername = "", newChatError = null)
                }
            is ChatListEvent.StartChatConfirmed -> startChat()
            is ChatListEvent.SearchQueryChanged ->
                _uiState.update { it.copy(searchQuery = event.query) }
            is ChatListEvent.DeleteChatSwiped -> deleteChat(event.chatId)
            is ChatListEvent.ErrorShown -> _uiState.update { it.copy(error = null) }
        }
    }

    private fun deleteChat(chatId: String) {
        if (chatId.isBlank() || currentUserId.isBlank()) return
        viewModelScope.launch {
            if (chatRepository.deleteChatForUser(chatId, currentUserId) is Result.Error) {
                _uiState.update { it.copy(error = "Couldn't delete the chat. Try again.") }
            }
        }
    }

    private fun startChat() {
        val state = _uiState.value
        if (state.isStartingChat) return

        val username = state.newChatUsername.trim().removePrefix("@")
        if (username.isEmpty()) {
            _uiState.update { it.copy(newChatError = "Enter a username") }
            return
        }
        if (username.equals(state.currentUser?.username, ignoreCase = true)) {
            _uiState.update { it.copy(newChatError = "That's your own username") }
            return
        }

        _uiState.update { it.copy(isStartingChat = true, newChatError = null) }
        viewModelScope.launch {
            val otherUser = when (val result = userRepository.findUserByUsername(username)) {
                is Result.Success -> result.data
                else -> {
                    failStartingChat("Couldn't search right now. Check your connection.")
                    return@launch
                }
            }
            if (otherUser == null) {
                failStartingChat("No LoopIn user found with that username")
                return@launch
            }

            when (val result = chatRepository.getOrCreateChat(currentUserId, otherUser.uid)) {
                is Result.Success -> {
                    _uiState.update {
                        it.copy(isStartingChat = false, showNewChatDialog = false, newChatUsername = "")
                    }
                    _navigateToChat.emit(result.data)
                }
                else -> failStartingChat("Couldn't start the chat. Check your connection.")
            }
        }
    }

    private fun failStartingChat(message: String) {
        _uiState.update { it.copy(isStartingChat = false, newChatError = message) }
    }
}
