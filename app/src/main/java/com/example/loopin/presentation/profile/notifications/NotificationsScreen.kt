package com.example.loopin.presentation.profile.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.loopin.ui.theme.*

@Composable
fun NotificationsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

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
            Text("Notifications", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(20.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Surface2)
        ) {
            NotificationToggleRow(
                title = "Push Notifications",
                subtitle = "Get notified when you receive a new message",
                checked = settings.pushEnabled,
                onCheckedChange = viewModel::setPushEnabled
            )
            HorizontalDivider(color = DividerSubtle, thickness = 0.5.dp)
            NotificationToggleRow(
                title = "Message Previews",
                subtitle = "Show the message text inside notifications",
                checked = settings.messagePreviewEnabled,
                onCheckedChange = viewModel::setMessagePreviewEnabled,
                enabled = settings.pushEnabled
            )
            HorizontalDivider(color = DividerSubtle, thickness = 0.5.dp)
            NotificationToggleRow(
                title = "Sound",
                subtitle = "Play a sound for incoming messages",
                checked = settings.soundEnabled,
                onCheckedChange = viewModel::setSoundEnabled,
                enabled = settings.pushEnabled
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "These preferences are saved on this device and apply the next time push notifications are sent.",
            color = TextMuted,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun NotificationToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = if (enabled) TextPrimary else TextDim, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = TextMuted, fontSize = 12.sp)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                checkedTrackColor = OrangePrimary,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Surface3
            )
        )
    }
}