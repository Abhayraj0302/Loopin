package com.example.loopin.presentation.auth.usernamesetup

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import com.example.loopin.ui.components.PrimaryButton
import com.example.loopin.ui.theme.BgBase
import com.example.loopin.ui.theme.OrangePrimary
import com.example.loopin.ui.theme.TextPrimary
import com.example.loopin.ui.theme.TextSecondary

@Composable
fun UsernameSetupScreen(
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: UsernameSetupViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onSaved()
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
            text = "Pick a Username 👤",
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Other users will find you by your unique\n@username.",
            color = TextSecondary,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.height(36.dp))

        AppTextField(
            value = uiState.username,
            onValueChange = { viewModel.onEvent(UsernameSetupEvent.UsernameChanged(it)) },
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

        Spacer(modifier = Modifier.height(36.dp))

        PrimaryButton(
            text = "Continue",
            onClick = { viewModel.onEvent(UsernameSetupEvent.SaveClicked) },
            isLoading = uiState.isLoading
        )

        Spacer(modifier = Modifier.height(35.dp))
    }
}
