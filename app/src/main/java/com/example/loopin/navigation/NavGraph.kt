package com.example.loopin.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.loopin.presentation.auth.login.LoginScreen
import com.example.loopin.presentation.auth.signup.SignupScreen
import com.example.loopin.presentation.chat.ChatDetailScreen
import com.example.loopin.presentation.chatlist.ChatListScreen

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
        composable(Routes.PROFILE.route) { }
        composable(Routes.CHATLIST.route) {
            ChatListScreen(
                onChatClick = { chatId ->
                    navController.navigate(Routes.CHATDETAIL.CHAT(chatId))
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
    }
}