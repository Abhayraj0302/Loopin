package com.example.loopin.navigation

sealed class Routes(val route: String) {

    object LOGIN : Routes("login")
    object SIGNUP : Routes("signup")
    object USERNAME_SETUP : Routes("username_setup")
    object CHATLIST : Routes("chat_list")
    object PROFILE : Routes("profile")
    object EDIT_PROFILE : Routes("profile/edit")
    object NOTIFICATIONS : Routes("profile/notifications")
    object ACCOUNT : Routes("profile/account")
    object ABOUT : Routes("profile/about")

    /** Someone else's profile. The chat id lets the screen show shared photos and block the chat. */
    object USER_PROFILE : Routes("user/{user_id}?chat_id={chat_id}") {
        fun of(userId: String, chatId: String) = "user/$userId?chat_id=$chatId"
    }

    object CHATDETAIL : Routes("chat/{chat_id}") {
        fun CHAT(chatId: String) = "chat/$chatId"
    }
}