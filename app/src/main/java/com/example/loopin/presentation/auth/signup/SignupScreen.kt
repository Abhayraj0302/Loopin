package com.example.loopin.presentation.auth.signup

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.loopin.R
import com.example.loopin.ui.components.AppTextField
import com.example.loopin.ui.components.PasswordTextField
import com.example.loopin.ui.components.PrimaryButton
import com.example.loopin.ui.theme.BgBase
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
            onSignUpSuccess()
        }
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
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.align(Alignment.Start)
        ) {
            Image(
                painter = painterResource(R.drawable.loopinlogo),
                contentDescription = null,
                modifier = Modifier.size(60.dp)
            )
            Text(
                text = "Loop",
                color = Color.White,
                fontSize = 35.sp,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                letterSpacing = 3.sp
            )
            Text(
                text = "In",
                color = OrangePrimary,
                fontSize = 35.sp,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.sp
            )
        }
        Spacer(modifier = Modifier.height(36.dp))

        Text(
            text = "Create Account 🚀",
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Sign up to start connecting with\nyour friends.",
            color = TextSecondary,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.height(36.dp))

        AppTextField(
            value = uiState.name,
            onValueChange = { viewModel.onEvent(SignupEvent.NameChanged(it)) },
            placeholder = "John Doe",
            label = "Full Name",
            error = uiState.nameError
        )

        Spacer(modifier = Modifier.height(16.dp))

        AppTextField(
            value = uiState.username,
            onValueChange = { viewModel.onEvent(SignupEvent.UsernameChanged(it)) },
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

        Spacer(modifier = Modifier.height(16.dp))

        AppTextField(
            value = uiState.email,
            onValueChange = { viewModel.onEvent(SignupEvent.EmailChanged(it)) },
            placeholder = "Loop-in@gmail.com",
            label = "Email",
            error = uiState.emailError
        )

        Spacer(modifier = Modifier.height(16.dp))

        PasswordTextField(
            value = uiState.password,
            onValueChange = { viewModel.onEvent(SignupEvent.PasswordChange(it)) },
            label = "Password",
            placeholder = "••••••••••",
            error = uiState.passwordError
        )
        Spacer(modifier = Modifier.height(16.dp))

        PasswordTextField(
            value = uiState.confirmPassword,
            onValueChange = { viewModel.onEvent(SignupEvent.ConfirmPasswordChange(it)) },
            label = "Confirm Password",
            placeholder = "••••••••••",
            error = uiState.confirmPasswordError
        )

        Spacer(modifier = Modifier.height(36.dp))

        PrimaryButton(
            text = "Sign Up",
            onClick = { viewModel.onEvent(SignupEvent.SignupClicked) },
            isLoading = uiState.isLoading
        )

        Spacer(modifier = Modifier.height(35.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Already have an account? ",
                color = TextSecondary,
                fontSize = 14.sp
            )
            Text(
                text = "Sign In",
                color = OrangePrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.clickable { onSignInClick() }
            )
        }

        Spacer(modifier = Modifier.height(35.dp))
    }
}
