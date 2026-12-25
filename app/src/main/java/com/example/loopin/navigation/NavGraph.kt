package com.example.loopin.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavGraphBuilder
import com.example.loopin.presentation.profile.about.AboutScreen
import com.example.loopin.presentation.profile.account.AccountScreen
import com.example.loopin.presentation.userprofile.UserProfileScreen
import com.example.loopin.ui.components.LocalNavAnimatedVisibilityScope
import com.example.loopin.ui.components.LocalSharedTransitionScope
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.loopin.presentation.auth.login.LoginScreen
import com.example.loopin.presentation.auth.signup.SignupScreen
import com.example.loopin.presentation.auth.usernamesetup.UsernameSetupScreen
import com.example.loopin.presentation.chat.ChatDetailScreen
import com.example.loopin.presentation.chatlist.ChatListScreen
import com.example.loopin.presentation.profile.ProfileScreen
import com.example.loopin.presentation.profile.editprofile.EditProfileScreen
import com.example.loopin.presentation.profile.notifications.NotificationsScreen

private const val TRANSITION_MILLIS = 250

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String = Routes.LOGIN.route
) {
    // Taps are only acted on while the screen they came from is on top, so a quick
    // double tap can't open a destination twice or pop two screens at once.
    fun NavBackStackEntry.goBack() {
        if (isResumed()) navController.popBackStack()
    }

    SharedTransitionLayout {
    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = {
            slideInHorizontally(tween(TRANSITION_MILLIS)) { it / 4 } + fadeIn(tween(TRANSITION_MILLIS))
        },
        exitTransition = { fadeOut(tween(TRANSITION_MILLIS)) },
        popEnterTransition = { fadeIn(tween(TRANSITION_MILLIS)) },
        popExitTransition = {
            slideOutHorizontally(tween(TRANSITION_MILLIS)) { it / 4 } + fadeOut(tween(TRANSITION_MILLIS))
        }
    ) {
        screen(Routes.LOGIN.route) { entry ->
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Routes.CHATLIST.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onUsernameSetupRequired = {
                    navController.navigate(Routes.USERNAME_SETUP.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onSignUpClick = {
                    if (entry.isResumed()) navController.navigate(Routes.SIGNUP.route)
                }
            )
        }
        screen(Routes.SIGNUP.route) { entry ->
            SignupScreen(
                onSignUpSuccess = {
                    // Clear the whole auth flow, so Back from the chat list
                    // doesn't land on the login screen.
                    navController.navigate(Routes.CHATLIST.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onSignInClick = {
                    // Sign-up is always opened from the login screen, so going back returns
                    // there with whatever was already typed.
                    if (entry.isResumed() && !navController.popBackStack()) {
                        navController.navigate(Routes.LOGIN.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }
        screen(Routes.USERNAME_SETUP.route) {
            UsernameSetupScreen(
                onSaved = {
                    navController.navigate(Routes.CHATLIST.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        screen(Routes.CHATLIST.route) { entry ->
            ChatListScreen(
                onChatClick = { chatId ->
                    if (entry.isResumed()) navController.navigate(Routes.CHATDETAIL.CHAT(chatId))
                },
                onProfileClick = {
                    if (entry.isResumed()) navController.navigate(Routes.PROFILE.route)
                }
            )
        }
        screen(
            route = Routes.CHATDETAIL.route,
            arguments = listOf(navArgument("chat_id") { type = NavType.StringType })
        ) { entry ->
            // The view model reads the chat id from the route.
            ChatDetailScreen(
                onBackClick = { entry.goBack() },
                onProfileClick = { userId, chatId ->
                    if (entry.isResumed()) navController.navigate(Routes.USER_PROFILE.of(userId, chatId))
                }
            )
        }
        screen(Routes.PROFILE.route) { entry ->
            ProfileScreen(
                onBackClick = { entry.goBack() },
                onEditProfileClick = {
                    if (entry.isResumed()) navController.navigate(Routes.EDIT_PROFILE.route)
                },
                onNotificationsClick = {
                    if (entry.isResumed()) navController.navigate(Routes.NOTIFICATIONS.route)
                },
                onAccountClick = {
                    if (entry.isResumed()) navController.navigate(Routes.ACCOUNT.route)
                },
                onAboutClick = {
                    if (entry.isResumed()) navController.navigate(Routes.ABOUT.route)
                },
                onLoggedOut = {
                    navController.navigate(Routes.LOGIN.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        screen(Routes.EDIT_PROFILE.route) { entry ->
            EditProfileScreen(onBackClick = { entry.goBack() })
        }
        screen(Routes.NOTIFICATIONS.route) { entry ->
            NotificationsScreen(onBackClick = { entry.goBack() })
        }
        screen(Routes.ACCOUNT.route) { entry ->
            AccountScreen(
                onBackClick = { entry.goBack() },
                onAccountDeleted = {
                    navController.navigate(Routes.LOGIN.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        screen(Routes.ABOUT.route) { entry ->
            AboutScreen(onBackClick = { entry.goBack() })
        }
        screen(
            route = Routes.USER_PROFILE.route,
            arguments = listOf(
                navArgument("user_id") { type = NavType.StringType },
                navArgument("chat_id") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { entry ->
            UserProfileScreen(onBackClick = { entry.goBack() })
        }
    }
    }
    }
}

/** A destination whose content can take part in shared-element transitions. */
private fun NavGraphBuilder.screen(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit
) {
    composable(route = route, arguments = arguments) { entry ->
        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
            content(entry)
        }
    }
}

private fun NavBackStackEntry.isResumed(): Boolean =
    lifecycle.currentState == Lifecycle.State.RESUMED
