package com.example.loopin.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.loopin.R
import com.example.loopin.ui.theme.OrangePrimary

/** The logo and "LoopIn" wordmark shown at the top of the sign-in screens. */
@Composable
fun BrandHeader(
    modifier: Modifier = Modifier,
    logoSize: Dp = 60.dp,
    fontSize: TextUnit = 35.sp
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Image(
            painter = painterResource(R.drawable.loopinlogo),
            contentDescription = null,
            modifier = Modifier.size(logoSize)
        )
        Text(
            text = "Loop",
            color = Color.White,
            fontSize = fontSize,
            fontWeight = FontWeight.Black,
            letterSpacing = 3.sp
        )
        Text(
            text = "In",
            color = OrangePrimary,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 3.sp
        )
    }
}
