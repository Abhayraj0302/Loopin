package com.example.loopin.presentation.chat

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.example.loopin.domain.model.Message
import com.example.loopin.ui.components.Base64Image
import kotlinx.coroutines.launch
import me.saket.telephoto.zoomable.rememberZoomableState
import me.saket.telephoto.zoomable.zoomable
import kotlin.math.abs

internal fun photoSharedKey(messageId: String): String = "photo_$messageId"

/**
 * A photo shown over the whole screen. It grows out of its message bubble, can be pinched
 * or double-tapped to zoom, and is dismissed by tapping it, pressing Back or flicking it away.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun PhotoViewer(
    message: Message,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dragY = remember { Animatable(0f) }
    val dismissDistance = with(LocalDensity.current) { 120.dp.toPx() }
    val dragProgress = (abs(dragY.value) / (dismissDistance * 3f)).coerceIn(0f, 1f)

    val request = remember(message.id) {
        ImageRequest.Builder(context)
            .data(Base64Image(message.id, message.mediaUrl))
            .memoryCacheKey("${message.id}_full")
            .placeholderMemoryCacheKey(message.id)
            .size(Size.ORIGINAL)
            .crossfade(false)
            .build()
    }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 1f - dragProgress * 0.85f))
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta ->
                    scope.launch { dragY.snapTo(dragY.value + delta) }
                },
                onDragStopped = {
                    if (abs(dragY.value) > dismissDistance) {
                        onDismiss()
                    } else {
                        dragY.animateTo(0f, spring())
                    }
                }
            )
    ) {
        AsyncImage(
            model = request,
            contentDescription = "Photo",
            contentScale = ContentScale.Fit,
            modifier = with(sharedTransitionScope) {
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = dragY.value
                        scaleX = 1f - dragProgress * 0.25f
                        scaleY = 1f - dragProgress * 0.25f
                    }
                    .sharedElement(
                        rememberSharedContentState(photoSharedKey(message.id)),
                        animatedVisibilityScope
                    )
                    .zoomable(rememberZoomableState(), onClick = { onDismiss() })
            }
        )
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopStart)
                .systemBarsPadding()
                .padding(8.dp)
                .graphicsLayer { alpha = 1f - dragProgress * 3f }
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.5f))
        ) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
        }
    }
}
