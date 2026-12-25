package com.example.loopin.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.loopin.ui.theme.OrangePrimary
import com.example.loopin.ui.theme.Success

private enum class ButtonPhase { Idle, Loading, Success }

/**
 * The main call-to-action. Its label morphs into a spinner while [isLoading] and into a
 * check mark once [isSuccess], so the result of a tap is visible on the button itself.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    isSuccess: Boolean = false
) {
    val phase = when {
        isSuccess -> ButtonPhase.Success
        isLoading -> ButtonPhase.Loading
        else -> ButtonPhase.Idle
    }
    val busy = phase != ButtonPhase.Idle

    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        enabled = enabled && !busy,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = OrangePrimary,
            contentColor = Color.White,
            // While working, the button keeps its colour instead of greying out.
            disabledContainerColor = when (phase) {
                ButtonPhase.Success -> Success
                ButtonPhase.Loading -> OrangePrimary.copy(alpha = 0.85f)
                ButtonPhase.Idle -> OrangePrimary.copy(alpha = 0.35f)
            },
            disabledContentColor = if (busy) Color.White else Color.White.copy(alpha = 0.6f)
        )
    ) {
        AnimatedContent(
            targetState = phase,
            transitionSpec = {
                (fadeIn() + scaleIn(spring(dampingRatio = 0.6f), initialScale = 0.6f)) togetherWith
                    (fadeOut() + scaleOut(targetScale = 0.6f))
            },
            label = "buttonContent"
        ) { current ->
            when (current) {
                ButtonPhase.Loading -> CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
                ButtonPhase.Success -> Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Done",
                    modifier = Modifier.size(26.dp)
                )
                ButtonPhase.Idle -> Text(
                    text = text,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
