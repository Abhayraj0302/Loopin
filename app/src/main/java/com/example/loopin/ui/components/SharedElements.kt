package com.example.loopin.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

/** The app-wide shared-transition scope, set up around the navigation graph. */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** The visibility scope of the navigation destination currently being composed. */
val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Marks this element as the same thing as the element with the same [key] on another
 * screen, so it glides from one place to the other during navigation instead of
 * disappearing and reappearing. Does nothing outside the navigation graph (previews).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedNavElement(key: String): Modifier {
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val visibilityScope = LocalNavAnimatedVisibilityScope.current ?: return this
    return with(sharedScope) {
        this@sharedNavElement.sharedElement(rememberSharedContentState(key), visibilityScope)
    }
}

fun avatarSharedKey(uid: String): String = "avatar_$uid"
