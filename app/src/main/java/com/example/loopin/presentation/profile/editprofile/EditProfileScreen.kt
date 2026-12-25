package com.example.loopin.presentation.profile.editprofile

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.example.loopin.ui.components.UsernameField
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.example.loopin.domain.model.MAX_ABOUT_LENGTH
import kotlinx.coroutines.delay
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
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
        if (uiState.isSaved) {
            // Long enough to see the button confirm the save.
            delay(450)
            onBackClick()
        }
    }

    EditProfileContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        modifier = modifier
    )
}

@Composable
private fun EditProfileContent(
    uiState: EditProfileUiState,
    onEvent: (EditProfileEvent) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { onEvent(EditProfileEvent.PhotoPicked(it)) }
    }
    val pickPhoto = {
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgBase)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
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
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(
                        enabled = !uiState.isSavingPhoto,
                        onClickLabel = "Change profile photo",
                        role = Role.Button,
                        onClick = pickPhoto
                    ),
                contentAlignment = Alignment.Center
            ) {
                InitialsAvatar(
                    name = uiState.name,
                    size = 104.dp,
                    uid = uiState.uid,
                    photoVersion = uiState.photoVersion
                )
                if (uiState.isSavingPhoto) {
                    Box(
                        Modifier.size(104.dp).background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            color = OrangePrimary,
                            strokeWidth = 2.5.dp
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = pickPhoto, enabled = !uiState.isSavingPhoto) {
                    Text(
                        if (uiState.photoVersion > 0L) "Change photo" else "Add photo",
                        color = OrangePrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                AnimatedVisibility(visible = uiState.photoVersion > 0L) {
                    TextButton(
                        onClick = { onEvent(EditProfileEvent.RemovePhotoClicked) },
                        enabled = !uiState.isSavingPhoto
                    ) {
                        Text("Remove", color = TextSecondary)
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        AppTextField(
            value = uiState.name,
            onValueChange = { onEvent(EditProfileEvent.NameChanged(it)) },
            placeholder = "Your name",
            label = "Name",
            error = uiState.nameError,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )

        Spacer(Modifier.height(16.dp))

        UsernameField(
            value = uiState.username,
            onValueChange = { onEvent(EditProfileEvent.UsernameChanged(it)) },
            isChecking = uiState.isCheckingUsername,
            isAvailable = uiState.isUsernameAvailable,
            error = uiState.usernameError,
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )

        Spacer(Modifier.height(16.dp))

        AppTextField(
            value = uiState.about,
            onValueChange = { onEvent(EditProfileEvent.AboutChanged(it)) },
            placeholder = "A line about you",
            label = "About",
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )
        Text(
            "${uiState.about.length}/${MAX_ABOUT_LENGTH}",
            color = TextMuted,
            fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, end = 4.dp),
            textAlign = TextAlign.End
        )

        Spacer(Modifier.height(16.dp))

        AppTextField(
            value = uiState.email,
            onValueChange = {},
            placeholder = "Email",
            label = "Email (can't be changed)",
            readOnly = true
        )

        uiState.error?.let { error ->
            Spacer(Modifier.height(12.dp))
            Text(error, color = Error, fontSize = 13.sp)
        }

        Spacer(Modifier.height(28.dp))

        PrimaryButton(
            text = "Save Changes",
            onClick = {
                focusManager.clearFocus()
                onEvent(EditProfileEvent.SaveClicked)
            },
            isLoading = uiState.isLoading,
            isSuccess = uiState.isSaved
        )

        Spacer(Modifier.height(24.dp))
    }
}
