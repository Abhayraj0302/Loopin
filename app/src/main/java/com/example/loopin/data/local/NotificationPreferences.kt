package com.example.loopin.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "notification_prefs")

@Singleton
class NotificationPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val PUSH_ENABLED = booleanPreferencesKey("push_enabled")
        val MESSAGE_PREVIEW = booleanPreferencesKey("message_preview_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    }

    val settings: Flow<NotificationSettings> = context.dataStore.data.map { prefs ->
        NotificationSettings(
            pushEnabled = prefs[Keys.PUSH_ENABLED] ?: true,
            messagePreviewEnabled = prefs[Keys.MESSAGE_PREVIEW] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true
        )
    }

    suspend fun setPushEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PUSH_ENABLED] = enabled }
    }

    suspend fun setMessagePreviewEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MESSAGE_PREVIEW] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }
}