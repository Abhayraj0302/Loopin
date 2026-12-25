package com.example.loopin.presentation.profile.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.loopin.BuildConfig
import com.example.loopin.ui.components.BrandHeader
import com.example.loopin.ui.components.ScreenTopBar
import com.example.loopin.ui.components.SectionHeader
import com.example.loopin.ui.components.SettingsGroup
import com.example.loopin.ui.components.popIn
import com.example.loopin.ui.components.staggeredEntrance
import com.example.loopin.ui.theme.BgBase
import com.example.loopin.ui.theme.TextMuted
import com.example.loopin.ui.theme.TextPrimary
import com.example.loopin.ui.theme.TextSecondary

private val DATA_FACTS = listOf(
    "Your email and password" to
        "Held by Firebase Authentication and used only to sign you in. Your email is never shown to other people.",
    "Your profile" to
        "Your name, @username, photo and about line are visible to anyone signed in to LoopIn.",
    "Your messages" to
        "Stored in Cloud Firestore. In the app only the two people in a chat can read it. Messages are not end-to-end encrypted.",
    "Online status" to
        "While the app is open, other people can see that you are online and when you were last seen.",
    "Deleting" to
        "Clearing or deleting a chat removes it for you only. Deleting your account removes your profile, photo and username."
)

private val LIBRARIES = listOf(
    "Jetpack Compose, Navigation, Lifecycle, DataStore" to "Apache License 2.0",
    "Kotlin and kotlinx.coroutines" to "Apache License 2.0",
    "Dagger Hilt" to "Apache License 2.0",
    "Firebase Android SDK" to "Apache License 2.0",
    "Coil" to "Apache License 2.0",
    "Telephoto" to "Apache License 2.0",
    "Haze" to "Apache License 2.0"
)

@Composable
fun AboutScreen(onBackClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgBase)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        ScreenTopBar(title = "About", onBackClick = onBackClick)

        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandHeader(modifier = Modifier.popIn())
            Spacer(Modifier.height(8.dp))
            Text(
                "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                color = TextMuted,
                fontSize = 13.sp
            )
        }

        Column(modifier = Modifier.staggeredEntrance(0)) {
            SectionHeader("Your data")
            SettingsGroup {
                DATA_FACTS.forEach { (title, body) -> InfoBlock(title, body) }
            }
        }

        Column(modifier = Modifier.staggeredEntrance(1)) {
            SectionHeader("Open-source licences")
            SettingsGroup {
                LIBRARIES.forEach { (name, licence) ->
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text(name, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Spacer(Modifier.height(0.dp))
                        Text(licence, color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(start = 12.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun InfoBlock(title: String, body: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(2.dp))
        Text(body, color = TextSecondary, fontSize = 13.sp, lineHeight = 18.sp)
    }
}
