# LoopIn 🚀

LoopIn is a modern, real-time messaging application for Android, built with the latest technologies to provide a seamless and secure communication experience. It features a unique handle system, real-time status updates, and a sleek Material 3 design.

## ✨ Key Features

- **Real-time Messaging**: Instant message delivery and synchronization powered by Firebase Firestore.
- **Unique `@usernames`**: Every user has a unique handle, making it easy to find and connect with friends without sharing sensitive emails.
- **Live Status Tracking**:
    - **Online/Offline**: See who's currently active.
    - **Last Seen**: Know when your friends were last online.
    - **Typing Indicators**: Real-time feedback when someone is typing, both inside the chat and in the conversation list.
- **Multimedia Support**: Send and receive images with optimized base64 compression.
- **Smart Inbox**:
    - Unread message counters.
    - Swipe-to-hide/delete chat history for a clean inbox.
    - Search through conversations by name or message content.
- **Secure Authentication**: Robust user authentication via Firebase Auth.

## 🛠 Tech Stack

- **UI**: [Jetpack Compose](https://developer.android.com/jetpack/compose) (Declarative UI)
- **Design System**: [Material 3](https://m3.material.io/)
- **Architecture**: MVVM (Model-View-ViewModel) with Clean Architecture principles
- **Dependency Injection**: [Hilt](https://dagger.dev/hilt/)
- **Backend**: 
    - **Firebase Auth**: User identity management.
    - **Firestore**: Real-time NoSQL database for messages and user profiles.
    - **FCM**: Firebase Cloud Messaging for notifications.

## 🚀 How It Works

LoopIn leverages Firebase's real-time listeners to ensure that every interaction—from a new message to a typing status—is synchronized instantly across all devices. The unique username system is managed through atomic Firestore transactions, ensuring handle uniqueness and data integrity.

## 📖 How to Use

1. **Sign Up**: Create an account using your email. During signup, you'll be prompted to pick a unique `@username`.
2. **Setup Handle**: If you're an existing user, the app will guide you through a mandatory handle setup before you can start chatting.
3. **Find Friends**: Tap the **+** button on the Chats screen and enter a friend's `@username` (e.g., `@johndoe`) to find them.
4. **Chat**: Start typing! You'll see real-time status updates as your friends read your messages or type back.
5. **Manage Profile**: Tap your avatar to view your profile, see your own handle, or edit your display name and username.

---
*Built with ❤️ using Kotlin and Jetpack Compose.*
