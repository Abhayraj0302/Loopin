package com.example.loopin.presentation.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.loopin.ui.components.InitialsAvatar
import com.example.loopin.ui.theme.*

@Composable
fun ProfileScreen(
    onBackClick: () -> Unit,
    onEditProfileClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onLoggedOut: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.loggedOut) {
        if (uiState.loggedOut) onLoggedOut()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgBase)
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 12.dp)) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(Modifier.width(4.dp))
            Text("Profile", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(24.dp))

        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            InitialsAvatar(name = uiState.user?.name.orEmpty(), size = 96.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                uiState.user?.name?.ifBlank { null } ?: "Your name",
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            if (!uiState.user?.username.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "@${uiState.user?.username}",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(uiState.user?.email.orEmpty(), color = TextSecondary, fontSize = 14.sp)
        }

        Spacer(Modifier.height(32.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Surface2)
        ) {
            ProfileRow(
                icon = Icons.Filled.Edit,
                label = "Edit Profile",
                onClick = onEditProfileClick
            )
            HorizontalDivider(color = DividerSubtle, thickness = 0.5.dp)
            ProfileRow(
                icon = Icons.Filled.Notifications,
                label = "Notifications",
                onClick = onNotificationsClick
            )
            HorizontalDivider(color = DividerSubtle, thickness = 0.5.dp)
            ProfileRow(
                icon = Icons.AutoMirrored.Filled.Logout,
                label = "Logout",
                labelColor = Error,
                iconTint = Error,
                onClick = { viewModel.onEvent(ProfileEvent.LogoutClicked) }
            )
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

@Composable
private fun ProfileRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    labelColor: androidx.compose.ui.graphics.Color = TextPrimary,
    iconTint: androidx.compose.ui.graphics.Color = OrangePrimary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, color = labelColor, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextSecondary)
    }
}