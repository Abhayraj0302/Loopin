package com.example.loopin.presentation.auth.usernamesetup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.loopin.ui.components.BrandHeader
import com.example.loopin.ui.components.popIn
import com.example.loopin.ui.components.shakeOnError
import kotlinx.coroutines.delay
import com.example.loopin.ui.components.PrimaryButton
import com.example.loopin.ui.components.UsernameField
import com.example.loopin.ui.theme.BgBase
import com.example.loopin.ui.theme.LoopInTheme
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
            // Long enough to see the button confirm before the screen changes.
            delay(450)
            onSaved()
        }
    }

    UsernameSetupContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        modifier = modifier
    )
}

@Composable
private fun UsernameSetupContent(
    uiState: UsernameSetupUiState,
    onEvent: (UsernameSetupEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    val submit = {
        focusManager.clearFocus()
        onEvent(UsernameSetupEvent.SaveClicked)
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
            text = "Pick a Username 👤",
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Other people will find you by your unique @username.",
            color = TextSecondary,
            fontSize = 15.sp,
            lineHeight = 20.sp
        )

        Spacer(modifier = Modifier.height(36.dp))

        UsernameField(
            value = uiState.username,
            onValueChange = { onEvent(UsernameSetupEvent.UsernameChanged(it)) },
            isChecking = uiState.isCheckingUsername,
            isAvailable = uiState.isUsernameAvailable,
            error = uiState.usernameError,
            modifier = Modifier.shakeOnError(uiState.usernameError),
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { submit() })
        )

        Spacer(modifier = Modifier.height(36.dp))

        PrimaryButton(
            text = "Continue",
            onClick = submit,
            isLoading = uiState.isLoading,
            isSuccess = uiState.isSaved,
            enabled = uiState.isUsernameAvailable == true
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun UsernameSetupScreenPreview() {
    LoopInTheme {
        UsernameSetupContent(
            uiState = UsernameSetupUiState(
                username = "johndoe",
                isUsernameAvailable = true
            ),
            onEvent = {}
        )
    }
}
