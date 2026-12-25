package com.example.loopin.presentation.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.loopin.domain.model.MESSAGE_TYPE_TEXT
import com.example.loopin.domain.model.Message
import com.example.loopin.domain.model.QUICK_REACTIONS
import com.example.loopin.ui.components.popIn
import com.example.loopin.ui.theme.DividerSubtle
import com.example.loopin.ui.theme.Error
import com.example.loopin.ui.theme.OrangePrimary
import com.example.loopin.ui.theme.Surface2
import com.example.loopin.ui.theme.Surface3
import com.example.loopin.ui.theme.TextPrimary

/** What can be done with a message: react to it, reply, copy it, or take it back. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MessageActionsSheet(
    message: Message,
    currentUserId: String,
    canReact: Boolean,
    onReaction: (String) -> Unit,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onDeleteForEveryone: () -> Unit,
    onDismiss: () -> Unit
) {
    val myReaction = message.reactions[currentUserId]
    val isOwn = message.senderId == currentUserId

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Surface2) {
        Column(modifier = Modifier.navigationBarsPadding().padding(bottom = 8.dp)) {
            if (canReact) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    QUICK_REACTIONS.forEach { emoji ->
                        val selected = emoji == myReaction
                        Box(
                            modifier = Modifier
                                .popIn()
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (selected) OrangePrimary.copy(alpha = 0.3f) else Surface3)
                                .clickable(role = Role.Button) { onReaction(emoji) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emoji, fontSize = 24.sp)
                        }
                    }
                }
                HorizontalDivider(
                    color = DividerSubtle,
                    thickness = 0.5.dp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                ActionRow(Icons.AutoMirrored.Filled.Reply, "Reply", onClick = onReply)
            }
            if (message.type == MESSAGE_TYPE_TEXT && message.text.isNotBlank()) {
                ActionRow(Icons.Filled.ContentCopy, "Copy text", onClick = onCopy)
            }
            if (isOwn && !message.isPending) {
                ActionRow(
                    Icons.Filled.DeleteOutline,
                    "Delete for everyone",
                    tint = Error,
                    onClick = onDeleteForEveryone
                )
            }
        }
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = TextPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(18.dp))
        Text(label, color = tint, fontSize = 16.sp)
    }
}
