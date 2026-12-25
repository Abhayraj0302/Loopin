package com.example.loopin.presentation.chat

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.core.common.ApplicationScope
import com.example.loopin.core.common.DispatcherProvider
import com.example.loopin.core.common.Result
import com.example.loopin.core.util.tickerFlow
import com.example.loopin.data.connectivity.ConnectivityObserver
import com.example.loopin.domain.model.Chat
import com.example.loopin.domain.model.MAX_MESSAGE_LENGTH
import com.example.loopin.domain.model.Message
import com.example.loopin.domain.model.ReplyInfo
import com.example.loopin.domain.repository.AuthRepository
import com.example.loopin.domain.repository.ChatRepository
import com.example.loopin.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.math.abs

private const val PAGE_SIZE = 30

/** How often "typing" is re-sent while the user keeps typing. */
private const val TYPING_RESEND_MILLIS = 3_000L

/** Typing stops being reported this long after the last keystroke. */
private const val TYPING_IDLE_MILLIS = 4_000L

/** How long the other user's typing indicator stays up after their last update. */
private const val TYPING_DISPLAY_MILLIS = 6_000L

/** Typing marks older than this are leftovers (for example from a killed app) and are ignored. */
private const val TYPING_MAX_AGE_MILLIS = 60_000L

private const val PRESENCE_REFRESH_MILLIS = 30_000L

@HiltViewModel
class ChatDetailViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val dispatcherProvider: DispatcherProvider,
    @ApplicationContext private val context: Context,
    @ApplicationScope private val appScope: CoroutineScope,
    private val connectivityObserver: ConnectivityObserver,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val chatId: String = savedStateHandle["chat_id"] ?: ""
    private val currentUserId: String = authRepository.getCurrentUser()?.uid.orEmpty()

    // The chat list has usually just shown this person, so their name and photo can be
    // on screen from the first frame instead of popping in.
    private val initialOtherUserId = Chat.otherParticipantFromId(chatId, currentUserId).orEmpty()
    private val initialOtherUser = userRepository.peekUser(initialOtherUserId)

    private val _uiState = MutableStateFlow(
        ChatDetailUiState(
            chatId = chatId,
            currentUserId = currentUserId,
            otherUserId = initialOtherUserId,
            otherUser = initialOtherUser,
            isOtherUserLoaded = initialOtherUser != null,
            otherUserIsOnline = initialOtherUser?.isActive() == true
        )
    )
    val uiState = _uiState.asStateFlow()

    // Only the newest page is observed live; older pages are fetched once as the user
    // scrolls up. Everything seen is kept here, so messages that slide out of the live
    // window (as new ones arrive) stay on screen.
    private val messagesById = HashMap<String, Message>()
    private var loadedMessages: List<Message> = emptyList()
    private var reachedStartOfHistory = true
    private var hasLoadedOlderPages = false
    private var loadMorePaused = false
    private var clearedAt = 0L

    private var isScreenVisible = false
    private var unreadCount = 0
    private var markReadFailed = false

    private var otherUserJob: Job? = null
    private var otherUserId: String? = null

    private var lastTypingMark: Long? = null
    private var typingDisplayJob: Job? = null
    private var typingIdleJob: Job? = null
    private var typingSentAt = 0L
    private var isReportingTyping = false

    init {
        if (chatId.isBlank() || currentUserId.isBlank()) {
            _uiState.update { it.copy(isLoading = false, error = "This chat couldn't be opened.") }
        } else {
            observeChat()
            observeMessages()
            observeConnectivity()
        }
    }

    fun onEvent(event: ChatDetailEvent) {
        when (event) {
            is ChatDetailEvent.MessageTextChanged -> onTextChanged(event.text)
            is ChatDetailEvent.SendClicked -> sendMessage()
            is ChatDetailEvent.ImageSelected -> sendImage(event.uri)
            is ChatDetailEvent.ClearHistoryClicked -> clearHistory()
            is ChatDetailEvent.LoadMoreMessages -> loadMore()
            is ChatDetailEvent.ErrorShown -> _uiState.update { it.copy(error = null) }
            is ChatDetailEvent.ReplyRequested ->
                if (!event.message.isDeleted) _uiState.update { it.copy(replyingTo = event.message) }
            is ChatDetailEvent.ReplyCancelled -> _uiState.update { it.copy(replyingTo = null) }
            is ChatDetailEvent.ReactionSelected -> react(event.message, event.emoji)
            is ChatDetailEvent.DeleteForEveryoneConfirmed -> deleteForEveryone(event.message)
            is ChatDetailEvent.UnblockClicked -> unblock()
            is ChatDetailEvent.ScreenVisibilityChanged -> {
                isScreenVisible = event.isVisible
                if (event.isVisible) markAsReadIfNeeded() else stopTyping()
            }
        }
    }

    // ── Chat metadata: other user, typing, read state ───────────────────────────────

    private fun observeChat() {
        viewModelScope.launch {
            chatRepository.observeChat(chatId).collect { result ->
                if (result is Result.Success) onChatUpdated(result.data)
            }
        }
    }

    private fun onChatUpdated(chat: Chat) {
        val otherUid = chat.otherParticipant(currentUserId)
        clearedAt = chat.clearedAtFor(currentUserId)
        unreadCount = chat.unreadFor(currentUserId)

        _uiState.update {
            it.copy(
                otherUserId = otherUid,
                otherUserLastReadAt = chat.lastReadAtFor(otherUid),
                isBlockedByMe = currentUserId in chat.blockedBy,
                isBlockedByOther = chat.blockedBy.any { uid -> uid != currentUserId }
            )
        }
        publishMessages()
        updateTypingIndicator(chat.typingAt(otherUid))
        markAsReadIfNeeded()

        if (otherUid.isNotBlank() && otherUid != otherUserId) {
            otherUserId = otherUid
            otherUserJob?.cancel()
            otherUserJob = viewModelScope.launch {
                // The ticker re-evaluates presence so a user whose heartbeat stops
                // drops to offline without needing a new snapshot.
                combine(
                    userRepository.observeUser(otherUid),
                    tickerFlow(PRESENCE_REFRESH_MILLIS)
                ) { user, now -> user to (user?.isActive(now) == true) }
                    .collect { (user, online) ->
                        _uiState.update {
                            it.copy(otherUser = user, otherUserIsOnline = online, isOtherUserLoaded = true)
                        }
                    }
            }
        }
    }

    /**
     * The indicator is driven by *changes* to the other user's typing mark, timed on this
     * device, so it doesn't depend on the two phones' clocks agreeing.
     */
    private fun updateTypingIndicator(typingMark: Long?) {
        if (typingMark == lastTypingMark) return
        lastTypingMark = typingMark
        typingDisplayJob?.cancel()

        val isFresh = typingMark != null &&
            abs(System.currentTimeMillis() - typingMark) < TYPING_MAX_AGE_MILLIS
        _uiState.update { it.copy(otherUserIsTyping = isFresh) }
        if (isFresh) {
            typingDisplayJob = viewModelScope.launch {
                delay(TYPING_DISPLAY_MILLIS)
                _uiState.update { it.copy(otherUserIsTyping = false) }
            }
        }
    }

    private fun markAsReadIfNeeded() {
        if (!isScreenVisible || unreadCount <= 0 || markReadFailed) return
        // Firestore applies the write locally at once, so the next chat snapshot already
        // shows zero unread; a later incoming message raises it and triggers this again.
        unreadCount = 0
        viewModelScope.launch {
            if (chatRepository.markChatAsRead(chatId, currentUserId) is Result.Error) {
                // Don't keep retrying a write the server rejects.
                markReadFailed = true
            }
        }
    }

    // ── Messages ────────────────────────────────────────────────────────────────────

    private fun observeMessages() {
        viewModelScope.launch {
            chatRepository.getMessages(chatId, PAGE_SIZE).collect { result ->
                when (result) {
                    is Result.Loading -> Unit
                    is Result.Success -> {
                        result.data.forEach { messagesById[it.id] = it }
                        if (!hasLoadedOlderPages) {
                            reachedStartOfHistory = result.data.size < PAGE_SIZE
                        }
                        loadMorePaused = false
                        publishMessages(loaded = true)
                    }
                    is Result.Error -> _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            error = "Couldn't load messages. Check your connection."
                        )
                    }
                }
            }
        }
    }

    private fun observeConnectivity() {
        viewModelScope.launch {
            connectivityObserver.isOnline.collect { online ->
                _uiState.update { it.copy(isOffline = !online) }
                if (online) {
                    // Things that gave up while offline get another chance.
                    loadMorePaused = false
                    markReadFailed = false
                    publishMessages()
                    markAsReadIfNeeded()
                }
            }
        }
    }

    private fun publishMessages(loaded: Boolean = false) {
        loadedMessages = messagesById.values.sortedWith(compareBy({ it.timestamp }, { it.id }))
        val visible = loadedMessages.filter { it.isPending || it.timestamp > clearedAt }
        val oldestLoaded = loadedMessages.firstOrNull()?.timestamp ?: 0L
        val hasMore = !reachedStartOfHistory && !loadMorePaused && oldestLoaded > clearedAt
        _uiState.update {
            it.copy(
                messages = visible,
                hasMoreMessages = hasMore,
                isLoading = if (loaded) false else it.isLoading
            )
        }
    }

    private fun loadMore() {
        val state = _uiState.value
        if (!state.hasMoreMessages || state.isLoadingMore || state.isLoading) return
        val oldest = loadedMessages.firstOrNull { !it.isPending } ?: return
        _uiState.update { it.copy(isLoadingMore = true) }

        viewModelScope.launch {
            when (val result = chatRepository.getOlderMessages(chatId, oldest.id, PAGE_SIZE)) {
                is Result.Success -> {
                    val page = result.data
                    page.messages.forEach { messagesById.putIfAbsent(it.id, it) }
                    hasLoadedOlderPages = true
                    reachedStartOfHistory = page.reachedStart
                    // Nothing came back and it isn't the start: we're offline with nothing
                    // more cached. Stop asking until the connection returns.
                    loadMorePaused = page.messages.isEmpty() && !page.reachedStart
                    _uiState.update { it.copy(isLoadingMore = false) }
                    publishMessages()
                }
                is Result.Error -> {
                    loadMorePaused = true
                    _uiState.update {
                        it.copy(isLoadingMore = false, error = "Couldn't load older messages.")
                    }
                    publishMessages()
                }
                is Result.Loading -> Unit
            }
        }
    }

    private fun sendMessage() {
        val state = _uiState.value
        val text = state.messageText.trim()
        if (text.isEmpty() || !state.canSend) return
        val replyTo = state.replyingTo?.toReplyInfo()

        // The message appears in the list immediately as pending, so the input is
        // cleared straight away and the next message can be typed without waiting.
        _uiState.update { it.copy(messageText = "", replyingTo = null) }
        stopTyping()

        viewModelScope.launch {
            if (chatRepository.sendMessage(chatId, currentUserId, text, replyTo) is Result.Error) {
                _uiState.update {
                    it.copy(
                        error = "Message couldn't be sent.",
                        // Hand the text back if the box is still empty, so it isn't lost.
                        messageText = it.messageText.ifEmpty { text }
                    )
                }
            }
        }
    }

    private fun sendImage(uri: Uri) {
        val state = _uiState.value
        if (state.isPreparingImage || !state.canSend) return
        val replyTo = state.replyingTo?.toReplyInfo()
        _uiState.update { it.copy(isPreparingImage = true, replyingTo = null) }

        viewModelScope.launch {
            val bytes = withContext(dispatcherProvider.io) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }.getOrNull()
            }
            val prepared = if (bytes == null) {
                Result.Error(Exception("This image couldn't be read. Try a different one."))
            } else {
                chatRepository.prepareImage(bytes)
            }
            _uiState.update { it.copy(isPreparingImage = false) }

            when (prepared) {
                is Result.Success -> {
                    if (chatRepository.sendImageMessage(chatId, currentUserId, prepared.data, replyTo)
                        is Result.Error) {
                        _uiState.update { it.copy(error = "Photo couldn't be sent.") }
                    }
                }
                is Result.Error -> _uiState.update {
                    it.copy(error = prepared.exception.message ?: "This image couldn't be sent.")
                }
                is Result.Loading -> Unit
            }
        }
    }

    private fun Message.toReplyInfo() = ReplyInfo(messageId = id, senderId = senderId, text = snippet())

    // ── Reactions, deleting, blocking ───────────────────────────────────────────────

    /**
     * Applies a change to a message on screen straight away. The live listener only covers
     * the newest page, so older messages would otherwise not show the change.
     */
    private fun patchMessage(messageId: String, change: (Message) -> Message) {
        val current = messagesById[messageId] ?: return
        messagesById[messageId] = change(current)
        publishMessages()
    }

    private fun react(message: Message, emoji: String) {
        if (message.isDeleted || message.isPending) return
        val previous = message.reactions[currentUserId]
        val next = if (previous == emoji) null else emoji

        patchMessage(message.id) {
            it.copy(
                reactions = if (next == null) it.reactions - currentUserId else it.reactions + (currentUserId to next)
            )
        }
        viewModelScope.launch {
            if (chatRepository.setReaction(chatId, message.id, currentUserId, next) is Result.Error) {
                patchMessage(message.id) {
                    it.copy(
                        reactions = if (previous == null) {
                            it.reactions - currentUserId
                        } else {
                            it.reactions + (currentUserId to previous)
                        }
                    )
                }
                _uiState.update { it.copy(error = "Couldn't update your reaction.") }
            }
        }
    }

    private fun deleteForEveryone(message: Message) {
        if (message.senderId != currentUserId || message.isPending || message.isDeleted) return
        val isLatest = loadedMessages.lastOrNull()?.id == message.id
        viewModelScope.launch {
            when (chatRepository.deleteMessageForEveryone(chatId, message.id, isLatest)) {
                is Result.Error -> _uiState.update { it.copy(error = "Couldn't delete the message.") }
                else -> {
                    patchMessage(message.id) {
                        it.copy(isDeleted = true, text = "", mediaUrl = "", mediaWidth = 0, mediaHeight = 0)
                    }
                    _uiState.update { state ->
                        if (state.replyingTo?.id == message.id) state.copy(replyingTo = null) else state
                    }
                }
            }
        }
    }

    private fun unblock() {
        viewModelScope.launch {
            if (chatRepository.setBlocked(chatId, currentUserId, blocked = false) is Result.Error) {
                _uiState.update { it.copy(error = "Couldn't unblock. Try again.") }
            }
        }
    }

    private fun clearHistory() {
        viewModelScope.launch {
            if (chatRepository.clearChatForUser(chatId, currentUserId) is Result.Error) {
                _uiState.update { it.copy(error = "Couldn't clear the chat. Try again.") }
            }
        }
    }

    // ── Typing ──────────────────────────────────────────────────────────────────────

    private fun onTextChanged(text: String) {
        _uiState.update { it.copy(messageText = text.take(MAX_MESSAGE_LENGTH)) }
        if (text.isBlank()) {
            stopTyping()
            return
        }

        // Throttled: one write every few seconds while typing, not one per keystroke.
        val now = SystemClock.elapsedRealtime()
        if (!isReportingTyping || now - typingSentAt >= TYPING_RESEND_MILLIS) {
            isReportingTyping = true
            typingSentAt = now
            viewModelScope.launch { chatRepository.setTyping(chatId, currentUserId, true) }
        }

        typingIdleJob?.cancel()
        typingIdleJob = viewModelScope.launch {
            delay(TYPING_IDLE_MILLIS)
            stopTyping()
        }
    }

    private fun stopTyping() {
        if (!isReportingTyping) return
        isReportingTyping = false
        // Runs on the app scope so it still completes when the screen is closing.
        appScope.launch { chatRepository.setTyping(chatId, currentUserId, false) }
        typingIdleJob?.cancel()
    }

    override fun onCleared() {
        stopTyping()
        super.onCleared()
    }
}
