package com.example.loopin.navigation

sealed class Routes(val route: String) {

    object LOGIN : Routes("login")
    object SIGNUP : Routes("signup")
    object CHATLIST : Routes("chat_list")
    object PROFILE : Routes("profile")

    object CHATDETAIL : Routes("chat_list/{chat_id}") {
        fun CHAT(chatId: String) = "chat_list/$chatId"
    }
}