package com.example.loopin.navigation

sealed class Routes(val route: String) {

    object LOGIN : Routes("login")
    object SIGNUP : Routes("signup")
    object USERNAME_SETUP : Routes("username_setup")
    object CHATLIST : Routes("chat_list")
    object PROFILE : Routes("profile")
    object EDIT_PROFILE : Routes("profile/edit")
    object NOTIFICATIONS : Routes("profile/notifications")

    object CHATDETAIL : Routes("chat/{chat_id}") {
        fun CHAT(chatId: String) = "chat/$chatId"
    }
}