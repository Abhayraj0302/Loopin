package com.example.loopin.presentation.profile.account

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.loopin.ui.components.PasswordTextField
import com.example.loopin.ui.components.PrimaryButton
import com.example.loopin.ui.components.ScreenTopBar
import com.example.loopin.ui.components.SectionHeader
import com.example.loopin.ui.components.SettingsDivider
import com.example.loopin.ui.components.SettingsGroup
import com.example.loopin.ui.components.SettingsRow
import com.example.loopin.ui.components.shakeOnError
import com.example.loopin.ui.components.staggeredEntrance
import com.example.loopin.ui.theme.BgBase
import com.example.loopin.ui.theme.Error
import com.example.loopin.ui.theme.OrangePrimary
import com.example.loopin.ui.theme.Success
import com.example.loopin.ui.theme.Surface2
import com.example.loopin.ui.theme.TextPrimary
import com.example.loopin.ui.theme.TextSecondary
import com.example.loopin.ui.theme.Warning

@Composable
fun AccountScreen(
    onBackClick: () -> Unit,
    onAccountDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AccountViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val next = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(AccountEvent.ScreenResumed)
        onPauseOrDispose { }
    }
    LaunchedEffect(uiState.accountDeleted) {
        if (uiState.accountDeleted) onAccountDeleted()
    }
    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onEvent(AccountEvent.MessageShown)
        }
    }

    val submitPassword = {
        focusManager.clearFocus()
        viewModel.onEvent(AccountEvent.ChangePasswordClicked)
    }

    androidx.compose.foundation.layout.Box(modifier = modifier.fillMaxSize().background(BgBase)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            ScreenTopBar(title = "Account & security", onBackClick = onBackClick)

            Column(modifier = Modifier.staggeredEntrance(0)) {
                SectionHeader("Email")
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Filled.Email,
                        label = uiState.email.ifBlank { "No email" },
                        subtitle = "Used to sign in. It can't be changed.",
                        onClick = null,
                        trailing = null
                    )
                    SettingsDivider()
                    when (uiState.isEmailVerified) {
                        true -> SettingsRow(
                            icon = Icons.Filled.CheckCircle,
                            iconTint = Success,
                            label = "Email verified",
                            onClick = null,
                            trailing = null
                        )
                        false -> SettingsRow(
                            icon = Icons.Filled.ErrorOutline,
                            iconTint = Warning,
                            label = if (uiState.verificationSent) "Verification email sent" else "Email not verified",
                            subtitle = if (uiState.verificationSent) {
                                "Open the link in your inbox, then come back here."
                            } else {
                                "Verify it so you can always recover your account."
                            },
                            onClick = null,
                            trailing = {
                                if (uiState.isSendingVerification) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = OrangePrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    TextButton(onClick = { viewModel.onEvent(AccountEvent.SendVerificationClicked) }) {
                                        Text(
                                            if (uiState.verificationSent) "Resend" else "Verify",
                                            color = OrangePrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        )
                        null -> SettingsRow(
                            icon = Icons.Filled.Email,
                            iconTint = TextSecondary,
                            label = "Checking verification…",
                            onClick = null,
                            trailing = null
                        )
                    }
                }
            }

            Column(modifier = Modifier.staggeredEntrance(1)) {
                SectionHeader("Change password")
                PasswordTextField(
                    value = uiState.currentPassword,
                    onValueChange = { viewModel.onEvent(AccountEvent.CurrentPasswordChanged(it)) },
                    label = "Current password",
                    placeholder = "••••••••••",
                    error = uiState.currentPasswordError,
                    imeAction = ImeAction.Next,
                    keyboardActions = next,
                    modifier = Modifier.shakeOnError(uiState.currentPasswordError)
                )
                Spacer(Modifier.height(14.dp))
                PasswordTextField(
                    value = uiState.newPassword,
                    onValueChange = { viewModel.onEvent(AccountEvent.NewPasswordChanged(it)) },
                    label = "New password",
                    placeholder = "At least 6 characters",
                    error = uiState.newPasswordError,
                    imeAction = ImeAction.Next,
                    keyboardActions = next,
                    modifier = Modifier.shakeOnError(uiState.newPasswordError)
                )
                Spacer(Modifier.height(14.dp))
                PasswordTextField(
                    value = uiState.confirmPassword,
                    onValueChange = { viewModel.onEvent(AccountEvent.ConfirmPasswordChanged(it)) },
                    label = "Confirm new password",
                    placeholder = "••••••••••",
                    error = uiState.confirmPasswordError,
                    imeAction = ImeAction.Done,
                    keyboardActions = KeyboardActions(onDone = { submitPassword() }),
                    modifier = Modifier.shakeOnError(uiState.confirmPasswordError)
                )
                Spacer(Modifier.height(18.dp))
                PrimaryButton(
                    text = "Update password",
                    onClick = submitPassword,
                    isLoading = uiState.isChangingPassword,
                    isSuccess = uiState.passwordChanged
                )
                AnimatedVisibility(visible = uiState.passwordChanged) {
                    Text(
                        "Your password has been changed.",
                        color = Success,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }

            Column(modifier = Modifier.staggeredEntrance(2)) {
                SectionHeader("Danger zone")
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Filled.DeleteForever,
                        iconTint = Error,
                        label = "Delete account",
                        labelColor = Error,
                        subtitle = "Removes your profile, photo and username for good.",
                        onClick = { viewModel.onEvent(AccountEvent.DeleteAccountClicked) }
                    )
                }
            }

            Spacer(Modifier.height(32.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding()
        )
    }

    if (uiState.showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(AccountEvent.DeleteDismissed) },
            containerColor = Surface2,
            title = { Text("Delete your account?", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "This permanently deletes your profile, photo and username, and you won't be " +
                            "able to sign in again. Messages you sent stay in other people's chats.",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    Spacer(Modifier.height(16.dp))
                    PasswordTextField(
                        value = uiState.deletePassword,
                        onValueChange = { viewModel.onEvent(AccountEvent.DeletePasswordChanged(it)) },
                        label = "Password",
                        placeholder = "Enter your password",
                        error = uiState.deleteError,
                        keyboardActions = KeyboardActions(
                            onDone = { viewModel.onEvent(AccountEvent.DeleteConfirmed) }
                        ),
                        modifier = Modifier.fillMaxWidth().shakeOnError(uiState.deleteError)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.onEvent(AccountEvent.DeleteConfirmed) },
                    enabled = !uiState.isDeleting,
                    colors = ButtonDefaults.buttonColors(containerColor = Error, contentColor = Color.Black)
                ) {
                    if (uiState.isDeleting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.Black,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Delete forever", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.onEvent(AccountEvent.DeleteDismissed) },
                    enabled = !uiState.isDeleting
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
