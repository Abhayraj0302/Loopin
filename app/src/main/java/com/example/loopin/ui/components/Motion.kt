package com.example.loopin.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.loopin.ui.theme.OrangePrimary
import com.example.loopin.ui.theme.Surface2
import com.example.loopin.ui.theme.TextSecondary

/** A soft highlight that sweeps across a placeholder while its real content loads. */
fun Modifier.shimmer(): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "shimmerProgress"
    )
    drawWithCache {
        val band = size.width * 0.6f
        val start = progress * size.width
        val brush = Brush.linearGradient(
            colors = listOf(Surface2, Color(0xFF2E2E2E), Surface2),
            start = Offset(start, 0f),
            end = Offset(start + band, size.height)
        )
        onDrawBehind { drawRect(brush) }
    }
}

/** Three dots that bounce one after another, as shown while someone is typing. */
@Composable
fun TypingDots(
    modifier: Modifier = Modifier,
    color: Color = TextSecondary,
    dotSize: Dp = 7.dp
) {
    val transition = rememberInfiniteTransition(label = "typing")
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(dotSize * 0.6f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { index ->
            val lift by transition.animateFloat(
                initialValue = 0f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = keyframes {
                        durationMillis = 1100
                        0f at 0
                        1f at 220 using FastOutSlowInEasing
                        0f at 440
                        0f at 1100
                    },
                    initialStartOffset = StartOffset(index * 150)
                ),
                label = "dot$index"
            )
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .graphicsLayer {
                        translationY = -lift * dotSize.toPx() * 0.7f
                        alpha = 0.5f + lift * 0.5f
                    }
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

/** Shakes the content sideways each time [trigger] changes to a non-null value (a new error). */
fun Modifier.shakeOnError(trigger: Any?): Modifier = composed {
    val offset = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger != null) {
            offset.snapTo(0f)
            offset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 360
                    -10f at 45
                    10f at 110
                    -7f at 180
                    7f at 250
                    -3f at 310
                }
            )
        }
    }
    graphicsLayer { translationX = offset.value * density }
}

/** Scales the content up from nothing with a little bounce when it first appears. */
fun Modifier.popIn(): Modifier = composed {
    val scale = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 380f))
    }
    graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** A gently floating emoji over two pulsing rings: the picture used by empty states. */
@Composable
fun FloatingEmoji(emoji: String, modifier: Modifier = Modifier, size: Dp = 120.dp) {
    val transition = rememberInfiniteTransition(label = "floatingEmoji")
    val float by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "pulse"
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        repeat(2) { ring ->
            val phase = (pulse + ring * 0.5f) % 1f
            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        scaleX = 0.45f + phase * 0.55f
                        scaleY = 0.45f + phase * 0.55f
                        alpha = (1f - phase) * 0.35f
                    }
                    .clip(CircleShape)
                    .background(OrangePrimary)
            )
        }
        Box(
            modifier = Modifier
                .size(size * 0.6f)
                .clip(CircleShape)
                .background(Surface2),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emoji,
                fontSize = (size.value * 0.3f).sp,
                modifier = Modifier.graphicsLayer { translationY = float * 4.dp.toPx() }
            )
        }
    }
}
