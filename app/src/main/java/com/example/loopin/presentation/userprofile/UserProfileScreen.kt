package com.example.loopin.presentation.userprofile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.loopin.core.util.DateTimeUtils
import com.example.loopin.domain.model.Message
import com.example.loopin.presentation.chat.PhotoViewer
import com.example.loopin.presentation.chat.photoSharedKey
import com.example.loopin.ui.components.Base64Image
import com.example.loopin.ui.components.InitialsAvatar
import com.example.loopin.ui.components.ScreenTopBar
import com.example.loopin.ui.components.SectionHeader
import com.example.loopin.ui.components.SettingsDivider
import com.example.loopin.ui.components.SettingsGroup
import com.example.loopin.ui.components.SettingsRow
import com.example.loopin.ui.components.avatarSharedKey
import com.example.loopin.ui.components.sharedNavElement
import com.example.loopin.ui.components.shimmer
import com.example.loopin.ui.components.staggeredEntrance
import com.example.loopin.ui.theme.BgBase
import com.example.loopin.ui.theme.Error
import com.example.loopin.ui.theme.OrangePrimary
import com.example.loopin.ui.theme.Success
import com.example.loopin.ui.theme.Surface2
import com.example.loopin.ui.theme.TextMuted
import com.example.loopin.ui.theme.TextPrimary
import com.example.loopin.ui.theme.TextSecondary

private const val PHOTO_COLUMNS = 3

private enum class PendingConfirm { Block, ClearChat }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun UserProfileScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: UserProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingConfirm by remember { mutableStateOf<PendingConfirm?>(null) }
    var viewedPhoto by remember { mutableStateOf<Message?>(null) }
    // Kept after closing so the photo can still be drawn while it animates back.
    var lastViewedPhoto by remember { mutableStateOf<Message?>(null) }
    val user = uiState.user

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onEvent(UserProfileEvent.MessageShown)
        }
    }

    SharedTransitionLayout(modifier = modifier.fillMaxSize().background(BgBase)) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                ScreenTopBar(title = "", onBackClick = onBackClick)

                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    InitialsAvatar(
                        name = user?.name.orEmpty().ifBlank { user?.username.orEmpty() },
                        size = 120.dp,
                        uid = uiState.userId,
                        photoVersion = user?.photoVersion ?: 0L,
                        modifier = Modifier.sharedNavElement(avatarSharedKey(uiState.userId))
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = when {
                            !uiState.isUserLoaded -> ""
                            user == null -> "LoopIn user"
                            else -> user.displayName
                        },
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    if (user != null && user.username.isNotBlank() && user.name.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text("@${user.username}", color = OrangePrimary, fontSize = 14.sp)
                    }
                    if (user != null) {
                        Spacer(Modifier.height(6.dp))
                        val lastSeen = remember(user.lastSeen, uiState.isOnline) {
                            DateTimeUtils.formatLastSeen(user.lastSeen)
                        }
                        Text(
                            text = if (uiState.isOnline) "Online" else lastSeen,
                            color = if (uiState.isOnline) Success else TextSecondary,
                            fontSize = 13.sp
                        )
                    } else if (uiState.isUserLoaded) {
                        Spacer(Modifier.height(6.dp))
                        Text("This account no longer exists.", color = TextSecondary, fontSize = 13.sp)
                    }
                }

                if (user != null && (user.about.isNotBlank() || user.createdAt > 0L)) {
                    Column(modifier = Modifier.staggeredEntrance(0)) {
                        SectionHeader("About")
                        SettingsGroup {
                            Column(modifier = Modifier.padding(16.dp)) {
                                if (user.about.isNotBlank()) {
                                    Text(user.about, color = TextPrimary, fontSize = 15.sp, lineHeight = 21.sp)
                                }
                                val joined = remember(user.createdAt) { DateTimeUtils.formatMonthYear(user.createdAt) }
                                if (joined.isNotBlank()) {
                                    if (user.about.isNotBlank()) Spacer(Modifier.height(8.dp))
                                    Text("Joined $joined", color = TextMuted, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }

                if (uiState.hasChat && (uiState.isLoadingPhotos || uiState.photos.isNotEmpty())) {
                    Column(modifier = Modifier.staggeredEntrance(1)) {
                        SectionHeader("Shared photos")
                        if (uiState.isLoadingPhotos) {
                            PhotoRow {
                                repeat(PHOTO_COLUMNS) {
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .shimmer()
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                uiState.photos.chunked(PHOTO_COLUMNS).forEach { rowPhotos ->
                                    PhotoRow {
                                        rowPhotos.forEach { photo ->
                                            PhotoThumbnail(
                                                photo = photo,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .sharedElementWithCallerManagedVisibility(
                                                        rememberSharedContentState(photoSharedKey(photo.id)),
                                                        visible = viewedPhoto?.id != photo.id
                                                    )
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Surface2)
                                                    .clickable {
                                                        lastViewedPhoto = photo
                                                        viewedPhoto = photo
                                                    }
                                            )
                                        }
                                        // Keeps a short last row aligned with the ones above it.
                                        repeat(PHOTO_COLUMNS - rowPhotos.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }
                }

                Column(modifier = Modifier.staggeredEntrance(2)) {
                    Spacer(Modifier.height(24.dp))
                    SettingsGroup {
                        SettingsRow(
                            icon = Icons.AutoMirrored.Filled.Chat,
                            label = "Message",
                            onClick = onBackClick
                        )
                        if (uiState.hasChat) {
                            SettingsDivider()
                            SettingsRow(
                                icon = Icons.Filled.CleaningServices,
                                label = "Clear chat history",
                                subtitle = "Removes the messages for you only",
                                onClick = { pendingConfirm = PendingConfirm.ClearChat },
                                trailing = null
                            )
                            SettingsDivider()
                            SettingsRow(
                                icon = Icons.Filled.Block,
                                iconTint = Error,
                                labelColor = Error,
                                label = if (uiState.isBlockedByMe) "Unblock" else "Block",
                                subtitle = if (uiState.isBlockedByMe) {
                                    "You have blocked this chat"
                                } else {
                                    "Stops all messages in this chat"
                                },
                                onClick = {
                                    if (uiState.isBlockedByMe) {
                                        viewModel.onEvent(UserProfileEvent.BlockToggleConfirmed)
                                    } else {
                                        pendingConfirm = PendingConfirm.Block
                                    }
                                },
                                trailing = null
                            )
                        }
                    }
                }

                Spacer(Modifier.height(32.dp))
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
            )

            AnimatedVisibility(visible = viewedPhoto != null, enter = fadeIn(), exit = fadeOut()) {
                lastViewedPhoto?.let { photo ->
                    PhotoViewer(
                        message = photo,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this,
                        onDismiss = { viewedPhoto = null }
                    )
                }
            }
        }
    }

    pendingConfirm?.let { confirm ->
        val isBlock = confirm == PendingConfirm.Block
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            containerColor = Surface2,
            title = {
                Text(
                    if (isBlock) "Block ${user?.displayName ?: "this person"}?" else "Clear chat history?",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    if (isBlock) {
                        "Neither of you will be able to send messages in this chat until you unblock it."
                    } else {
                        "Messages are removed only for you. The other person keeps their copy."
                    },
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.onEvent(
                            if (isBlock) UserProfileEvent.BlockToggleConfirmed else UserProfileEvent.ClearChatConfirmed
                        )
                        pendingConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Error, contentColor = Color.Black)
                ) {
                    Text(if (isBlock) "Block" else "Clear", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun PhotoRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        content = content
    )
}

@Composable
private fun PhotoThumbnail(photo: Message, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val request = remember(photo.id) {
        ImageRequest.Builder(context)
            .data(Base64Image(photo.id, photo.mediaUrl))
            .memoryCacheKey(photo.id)
            .crossfade(true)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = "Shared photo",
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}
