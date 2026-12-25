package com.example.loopin.presentation.auth.signup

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardCapitalization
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
import com.example.loopin.ui.components.UsernameField
import com.example.loopin.ui.theme.BgBase
import com.example.loopin.ui.theme.LoopInTheme
import com.example.loopin.ui.theme.OrangePrimary
import com.example.loopin.ui.theme.TextPrimary
import com.example.loopin.ui.theme.TextSecondary

@Composable
fun SignupScreen(
    onSignUpSuccess: () -> Unit,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SignupViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isSignUpSuccessful) {
        if (uiState.isSignUpSuccessful) {
            // Long enough to see the button confirm before the screen changes.
            delay(450)
            onSignUpSuccess()
        }
    }

    SignupContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onSignInClick = onSignInClick,
        modifier = modifier
    )
}

@Composable
private fun SignupContent(
    uiState: SignupUiState,
    onEvent: (SignupEvent) -> Unit,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val next = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })

    val submit = {
        focusManager.clearFocus()
        onEvent(SignupEvent.SignupClicked)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgBase)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        BrandHeader(modifier = Modifier.popIn())

        Spacer(modifier = Modifier.height(36.dp))

        Text(
            text = "Create Account 🚀",
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Sign up to start connecting with your friends.",
            color = TextSecondary,
            fontSize = 15.sp,
            lineHeight = 20.sp
        )

        Spacer(modifier = Modifier.height(36.dp))

        AppTextField(
            value = uiState.name,
            onValueChange = { onEvent(SignupEvent.NameChanged(it)) },
            placeholder = "John Doe",
            label = "Full Name",
            error = uiState.nameError,
            modifier = Modifier.shakeOnError(uiState.nameError),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            keyboardActions = next
        )

        Spacer(modifier = Modifier.height(16.dp))

        UsernameField(
            value = uiState.username,
            onValueChange = { onEvent(SignupEvent.UsernameChanged(it)) },
            isChecking = uiState.isCheckingUsername,
            isAvailable = uiState.isUsernameAvailable,
            error = uiState.usernameError,
            modifier = Modifier.shakeOnError(uiState.usernameError),
            keyboardActions = next
        )

        Spacer(modifier = Modifier.height(16.dp))

        AppTextField(
            value = uiState.email,
            onValueChange = { onEvent(SignupEvent.EmailChanged(it)) },
            placeholder = "you@example.com",
            label = "Email",
            error = uiState.emailError,
            modifier = Modifier.shakeOnError(uiState.emailError),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Next
            ),
            keyboardActions = next
        )

        Spacer(modifier = Modifier.height(16.dp))

        PasswordTextField(
            value = uiState.password,
            onValueChange = { onEvent(SignupEvent.PasswordChange(it)) },
            label = "Password",
            placeholder = "At least 6 characters",
            error = uiState.passwordError,
            modifier = Modifier.shakeOnError(uiState.passwordError),
            imeAction = ImeAction.Next,
            keyboardActions = next
        )

        Spacer(modifier = Modifier.height(16.dp))

        PasswordTextField(
            value = uiState.confirmPassword,
            onValueChange = { onEvent(SignupEvent.ConfirmPasswordChange(it)) },
            label = "Confirm Password",
            placeholder = "••••••••••",
            error = uiState.confirmPasswordError,
            modifier = Modifier.shakeOnError(uiState.confirmPasswordError),
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { submit() })
        )

        Spacer(modifier = Modifier.height(36.dp))

        PrimaryButton(
            text = "Sign Up",
            onClick = submit,
            isLoading = uiState.isLoading,
        isSuccess = uiState.isSignUpSuccessful
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Already have an account?",
                color = TextSecondary,
                fontSize = 14.sp
            )
            TextButton(onClick = onSignInClick, enabled = !uiState.isLoading) {
                Text(
                    text = "Sign In",
                    color = OrangePrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun SignupScreenPreview() {
    LoopInTheme {
        SignupContent(
            uiState = SignupUiState(),
            onEvent = {},
            onSignInClick = {}
        )
    }
}
