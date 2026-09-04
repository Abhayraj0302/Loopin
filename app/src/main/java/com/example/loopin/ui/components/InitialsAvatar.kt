package com.example.loopin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.loopin.core.util.AvatarUtils
import com.example.loopin.ui.theme.AvatarBgDark
import com.example.loopin.ui.theme.BgBase
import com.example.loopin.ui.theme.OrangePrimary
import com.example.loopin.ui.theme.Success
import com.example.loopin.ui.theme.TextDim

@Composable
fun InitialsAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    isOnline: Boolean? = null,
    backgroundColor: androidx.compose.ui.graphics.Color = AvatarBgDark,
    textColor: androidx.compose.ui.graphics.Color = OrangePrimary
) {
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(backgroundColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = AvatarUtils.initialsFor(name),
                color = textColor,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value / 2.6).sp
            )
        }

        if (isOnline != null) {
            Box(
                modifier = Modifier
                    .size(size / 3.8f)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(BgBase)
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(if (isOnline) Success else TextDim)
                )
            }
        }
    }
}