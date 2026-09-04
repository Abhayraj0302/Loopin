package com.example.loopin.presentation.profile.editprofile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.loopin.ui.components.AppTextField
import com.example.loopin.ui.components.InitialsAvatar
import com.example.loopin.ui.components.PrimaryButton
import com.example.loopin.ui.theme.*

@Composable
fun EditProfileScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onBackClick()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgBase)
            .statusBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 12.dp)) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(Modifier.width(4.dp))
            Text("Edit Profile", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(20.dp))

        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            InitialsAvatar(name = uiState.name, size = 90.dp)
        }

        Spacer(Modifier.height(32.dp))

        AppTextField(
            value = uiState.name,
            onValueChange = { viewModel.onEvent(EditProfileEvent.NameChanged(it)) },
            placeholder = "Your name",
            label = "Name",
            error = uiState.nameError
        )

        Spacer(Modifier.height(16.dp))

        AppTextField(
            value = uiState.username,
            onValueChange = {
                val clean = if (it.startsWith("@")) it.substring(1) else it
                viewModel.onEvent(EditProfileEvent.UsernameChanged(clean))
            },
            placeholder = "johndoe123",
            label = "Username",
            error = uiState.usernameError,
            trailingIcon = {
                if (uiState.isCheckingUsername) {
                    Text(
                        text = "Checking...",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                } else if (uiState.isUsernameAvailable == true) {
                    Text(
                        text = "Available",
                        color = Color.Green,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                } else if (uiState.isUsernameAvailable == false && uiState.username.isNotBlank() && uiState.usernameError == "Username already taken") {
                    Text(
                        text = "Taken",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
            }
        )

        Spacer(Modifier.height(16.dp))

        AppTextField(
            value = uiState.email,
            onValueChange = {},
            placeholder = "Email",
            label = "Email (can't be changed)",
            readOnly = true
        )

        if (uiState.error != null) {
            Spacer(Modifier.height(12.dp))
            Text(uiState.error!!, color = Error, fontSize = 13.sp)
        }

        Spacer(Modifier.height(28.dp))

        PrimaryButton(
            text = "Save Changes",
            onClick = { viewModel.onEvent(EditProfileEvent.SaveClicked) },
            isLoading = uiState.isLoading
        )
    }
}