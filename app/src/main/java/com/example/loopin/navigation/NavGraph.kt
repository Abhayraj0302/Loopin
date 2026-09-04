package com.example.loopin.navigation

import androidx.compose.runtime.Composable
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

@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String = Routes.LOGIN.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Routes.LOGIN.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Routes.CHATLIST.route) {
                        popUpTo(Routes.LOGIN.route) { inclusive = true }
                    }
                },
                onUsernameSetupRequired = {
                    navController.navigate(Routes.USERNAME_SETUP.route) {
                        popUpTo(Routes.LOGIN.route) { inclusive = true }
                    }
                },
                onSignUpClick = {
                    navController.navigate(Routes.SIGNUP.route)
                }
            )
        }
        composable(Routes.SIGNUP.route) {
            SignupScreen(
                onSignUpSuccess = {
                    navController.navigate(Routes.CHATLIST.route) {
                        popUpTo(Routes.SIGNUP.route) { inclusive = true }
                    }
                },
                onSignInClick = {
                    navController.navigate(Routes.LOGIN.route) {
                        popUpTo(Routes.SIGNUP.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.USERNAME_SETUP.route) {
            UsernameSetupScreen(
                onSaved = {
                    navController.navigate(Routes.CHATLIST.route) {
                        popUpTo(Routes.USERNAME_SETUP.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.CHATLIST.route) {
            ChatListScreen(
                onChatClick = { chatId ->
                    navController.navigate(Routes.CHATDETAIL.CHAT(chatId))
                },
                onProfileClick = {
                    navController.navigate(Routes.PROFILE.route)
                }
            )
        }
        composable(
            route = Routes.CHATDETAIL.route,
            arguments = listOf(navArgument("chat_id") { type = NavType.StringType })
        ) { backStackEntry ->
            val chatId = backStackEntry.arguments?.getString("chat_id")
            ChatDetailScreen(
                chatId = chatId ?: "",
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(Routes.PROFILE.route) {
            ProfileScreen(
                onBackClick = { navController.popBackStack() },
                onEditProfileClick = { navController.navigate(Routes.EDIT_PROFILE.route) },
                onNotificationsClick = { navController.navigate(Routes.NOTIFICATIONS.route) },
                onLoggedOut = {
                    navController.navigate(Routes.LOGIN.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.EDIT_PROFILE.route) {
            EditProfileScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(Routes.NOTIFICATIONS.route) {
            NotificationsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}