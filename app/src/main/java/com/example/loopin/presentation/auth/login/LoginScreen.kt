package com.example.loopin.presentation.auth.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.loopin.ui.components.AppTextField
import com.example.loopin.ui.components.BrandHeader
import com.example.loopin.ui.components.popIn
import com.example.loopin.ui.components.shakeOnError
import kotlinx.coroutines.delay
import com.example.loopin.ui.components.PasswordTextField
import com.example.loopin.ui.components.PrimaryButton
import com.example.loopin.ui.theme.BgBase
import com.example.loopin.ui.theme.LoopInTheme
import com.example.loopin.ui.theme.OrangePrimary
import com.example.loopin.ui.theme.Success
import com.example.loopin.ui.theme.Surface2
import com.example.loopin.ui.theme.TextPrimary
import com.example.loopin.ui.theme.TextSecondary

private val EmailKeyboard = KeyboardOptions(
    keyboardType = KeyboardType.Email,
    autoCorrectEnabled = false,
    imeAction = ImeAction.Next
)

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onUsernameSetupRequired: () -> Unit,
    onSignUpClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isLoginSuccessful) {
        if (uiState.isLoginSuccessful) {
            // Long enough to see the button confirm before the screen changes.
            delay(450)
            onLoginSuccess()
        }
    }

    LaunchedEffect(uiState.needsUsernameSetup) {
        if (uiState.needsUsernameSetup) onUsernameSetupRequired()
    }

    LoginContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onSignUpClick = onSignUpClick,
        modifier = modifier
    )
}

@Composable
private fun LoginContent(
    uiState: LoginUiState,
    onEvent: (LoginEvent) -> Unit,
    onSignUpClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    val submit = {
        focusManager.clearFocus()
        onEvent(LoginEvent.LoginClicked)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgBase)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        BrandHeader(modifier = Modifier.popIn())

        Spacer(modifier = Modifier.height(36.dp))

        Text(
            text = "Welcome back \uD83D\uDC4B",
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Sign in to continue your conversations.",
            color = TextSecondary,
            fontSize = 15.sp,
            lineHeight = 20.sp
        )

        Spacer(modifier = Modifier.height(36.dp))

        AppTextField(
            value = uiState.email,
            onValueChange = { onEvent(LoginEvent.EmailChanged(it)) },
            placeholder = "you@example.com",
            label = "Email",
            error = uiState.emailError,
            modifier = Modifier.shakeOnError(uiState.emailError),
            keyboardOptions = EmailKeyboard,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )

        Spacer(modifier = Modifier.height(16.dp))

        PasswordTextField(
            value = uiState.password,
            onValueChange = { onEvent(LoginEvent.PasswordChange(it)) },
            label = "Password",
            placeholder = "••••••••••",
            error = uiState.passwordError,
            modifier = Modifier.shakeOnError(uiState.passwordError),
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { submit() })
        )

        TextButton(
            onClick = { onEvent(LoginEvent.ForgotPasswordClicked) },
            modifier = Modifier.align(Alignment.End)
        ) {
            Text(
                text = "Forgot password?",
                color = OrangePrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        PrimaryButton(
            text = "Log In",
            onClick = submit,
            isLoading = uiState.isLoading,
        isSuccess = uiState.isLoginSuccessful
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Don't have an account?",
                color = TextSecondary,
                fontSize = 14.sp
            )
            TextButton(onClick = onSignUpClick, enabled = !uiState.isLoading) {
                Text(
                    text = "Sign Up",
                    color = OrangePrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }

    if (uiState.showForgotPasswordDialog) {
        ForgotPasswordDialog(uiState = uiState, onEvent = onEvent)
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenPreview() {
    LoopInTheme {
        LoginContent(
            uiState = LoginUiState(),
            onEvent = {},
            onSignUpClick = {}
        )
    }
}

@Composable
private fun ForgotPasswordDialog(
    uiState: LoginUiState,
    onEvent: (LoginEvent) -> Unit
) {
    AlertDialog(
        onDismissRequest = { onEvent(LoginEvent.DismissForgotPasswordDialog) },
        containerColor = Surface2,
        title = {
            Text(
                text = "Reset password",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                if (uiState.resetEmailSent) {
                    Text(
                        text = "If an account exists for ${uiState.resetEmail.trim()}, a reset link is on " +
                            "its way. Check your inbox and spam folder.",
                        color = Success,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                } else {
                    Text(
                        text = "Enter your email address and we'll send you a link to reset your password.",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    AppTextField(
                        value = uiState.resetEmail,
                        onValueChange = { onEvent(LoginEvent.ResetEmailChanged(it)) },
                        placeholder = "you@example.com",
                        label = "Email",
                        error = uiState.resetEmailError,
                        modifier = Modifier.shakeOnError(uiState.resetEmailError),
                        containerColor = BgBase,
                        keyboardOptions = EmailKeyboard.copy(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { onEvent(LoginEvent.SendResetClicked) })
                    )
                }
            }
        },
        confirmButton = {
            when {
                uiState.resetEmailSent ->
                    TextButton(onClick = { onEvent(LoginEvent.DismissForgotPasswordDialog) }) {
                        Text("Done", color = OrangePrimary, fontWeight = FontWeight.Bold)
                    }
                uiState.isSendingReset ->
                    CircularProgressIndicator(
                        modifier = Modifier.padding(12.dp).size(20.dp),
                        color = OrangePrimary,
                        strokeWidth = 2.dp
                    )
                else ->
                    TextButton(onClick = { onEvent(LoginEvent.SendResetClicked) }) {
                        Text("Send link", color = OrangePrimary, fontWeight = FontWeight.Bold)
                    }
            }
        },
        dismissButton = {
            if (!uiState.resetEmailSent) {
                TextButton(onClick = { onEvent(LoginEvent.DismissForgotPasswordDialog) }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        }
    )
}
