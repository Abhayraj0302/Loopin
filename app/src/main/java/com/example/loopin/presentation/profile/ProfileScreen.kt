package com.example.loopin.presentation.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.loopin.core.util.DateTimeUtils
import com.example.loopin.ui.components.InitialsAvatar
import com.example.loopin.ui.components.SectionHeader
import com.example.loopin.ui.components.SettingsDivider
import com.example.loopin.ui.components.SettingsGroup
import com.example.loopin.ui.components.SettingsRow
import com.example.loopin.ui.components.avatarSharedKey
import com.example.loopin.ui.components.sharedNavElement
import com.example.loopin.ui.components.staggeredEntrance
import com.example.loopin.ui.theme.BgBase
import com.example.loopin.ui.theme.Error
import com.example.loopin.ui.theme.OrangePrimary
import com.example.loopin.ui.theme.Surface2
import com.example.loopin.ui.theme.TextMuted
import com.example.loopin.ui.theme.TextPrimary
import com.example.loopin.ui.theme.TextSecondary

@Composable
fun ProfileScreen(
    onBackClick: () -> Unit,
    onEditProfileClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onAccountClick: () -> Unit,
    onAboutClick: () -> Unit,
    onLoggedOut: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val user = uiState.user
    val username = user?.username.orEmpty()

    LaunchedEffect(uiState.loggedOut) {
        if (uiState.loggedOut) onLoggedOut()
    }

    // How far the big header has scrolled away: 0 at rest, 1 once the name is under the bar.
    val collapseRange = with(LocalDensity.current) { 150.dp.toPx() }
    val collapse by remember {
        derivedStateOf { (scrollState.value / collapseRange).coerceIn(0f, 1f) }
    }

    val copyUsername = {
        context.getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText("LoopIn username", "@$username"))
        // Android 13+ shows its own "copied" confirmation.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(context, "Username copied", Toast.LENGTH_SHORT).show()
        }
    }
    val shareUsername = {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Chat with me on LoopIn! My username is @$username")
        }
        context.startActivity(Intent.createChooser(intent, "Share your username"))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgBase)
            .statusBarsPadding()
    ) {
        // The bar's title starts as "Profile" and becomes the person once the header scrolls away.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(Modifier.width(4.dp))
            Box(modifier = Modifier.weight(1f)) {
                Text(
                    "Profile",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.graphicsLayer { alpha = 1f - collapse }
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.graphicsLayer {
                        alpha = collapse
                        translationY = (1f - collapse) * 12.dp.toPx()
                    }
                ) {
                    InitialsAvatar(
                        name = user?.name.orEmpty(),
                        size = 32.dp,
                        uid = user?.uid.orEmpty(),
                        photoVersion = user?.photoVersion ?: 0L
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        user?.displayName.orEmpty(),
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        // The header shrinks and fades as it leaves, handing over to the bar.
                        alpha = 1f - collapse
                        scaleX = 1f - collapse * 0.2f
                        scaleY = 1f - collapse * 0.2f
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                InitialsAvatar(
                    name = user?.name.orEmpty(),
                    size = 104.dp,
                    uid = user?.uid.orEmpty(),
                    photoVersion = user?.photoVersion ?: 0L,
                    modifier = Modifier
                        .sharedNavElement(avatarSharedKey(user?.uid.orEmpty()))
                        .clip(CircleShape)
                        .clickable(onClickLabel = "Edit profile", role = Role.Button, onClick = onEditProfileClick)
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    user?.name?.ifBlank { null } ?: "Your name",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                if (username.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Surface2)
                            .clickable(onClickLabel = "Copy username", role = Role.Button, onClick = copyUsername)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("@$username", color = OrangePrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                if (!user?.about.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        user?.about.orEmpty(),
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(10.dp))
                val joined = remember(user?.createdAt) { DateTimeUtils.formatMonthYear(user?.createdAt ?: 0L) }
                Text(
                    listOfNotNull(
                        user?.email?.ifBlank { null },
                        joined.ifBlank { null }?.let { "Joined $it" }
                    ).joinToString("  ·  "),
                    color = TextMuted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }

            Column(modifier = Modifier.staggeredEntrance(0)) {
                SectionHeader("Profile")
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Filled.Edit,
                        label = "Edit profile",
                        subtitle = "Photo, name, username and about",
                        onClick = onEditProfileClick
                    )
                    if (username.isNotBlank()) {
                        SettingsDivider()
                        SettingsRow(
                            icon = Icons.Filled.Share,
                            label = "Share my username",
                            subtitle = "Let friends find you on LoopIn",
                            onClick = shareUsername
                        )
                    }
                }
            }

            Column(modifier = Modifier.staggeredEntrance(1)) {
                SectionHeader("Settings")
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Filled.Security,
                        label = "Account & security",
                        subtitle = "Email, password, delete account",
                        onClick = onAccountClick
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Filled.Notifications,
                        label = "Notifications",
                        onClick = onNotificationsClick
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Filled.Info,
                        label = "About LoopIn",
                        onClick = onAboutClick
                    )
                }
            }

            Column(modifier = Modifier.staggeredEntrance(2)) {
                Spacer(Modifier.height(24.dp))
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.AutoMirrored.Filled.Logout,
                        label = if (uiState.isLoggingOut) "Logging out…" else "Log out",
                        labelColor = Error,
                        iconTint = Error,
                        onClick = { if (!uiState.isLoggingOut) viewModel.onEvent(ProfileEvent.LogoutClicked) },
                        trailing = if (uiState.isLoggingOut) {
                            {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Error,
                                    strokeWidth = 2.dp
                                )
                            }
                        } else {
                            null
                        }
                    )
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }

    if (uiState.showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(ProfileEvent.LogoutDismissed) },
            containerColor = Surface2,
            title = { Text("Log out?", color = TextPrimary) },
            text = { Text("You'll need to sign in again to see your chats.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { viewModel.onEvent(ProfileEvent.LogoutConfirmed) }) {
                    Text("Log out", color = Error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onEvent(ProfileEvent.LogoutDismissed) }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
