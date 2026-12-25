package com.example.loopin.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.loopin.ui.theme.OrangePrimary
import com.example.loopin.ui.theme.Success
import com.example.loopin.ui.theme.TextSecondary

/**
 * Text field for choosing an @username, with a live availability mark.
 * A leading "@" is dropped as it is typed, since it is not part of the handle.
 */
@Composable
fun UsernameField(
    value: String,
    onValueChange: (String) -> Unit,
    isChecking: Boolean,
    isAvailable: Boolean?,
    error: String?,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    AppTextField(
        value = value,
        onValueChange = { onValueChange(it.trim().removePrefix("@")) },
        placeholder = "johndoe123",
        label = "Username",
        modifier = modifier,
        error = error,
        leadingIcon = { Text("@", color = TextSecondary, fontSize = 16.sp) },
        trailingIcon = {
            when {
                isChecking -> CircularProgressIndicator(
                    modifier = Modifier.padding(end = 4.dp).size(18.dp),
                    color = OrangePrimary,
                    strokeWidth = 2.dp
                )
                isAvailable == true && error == null -> Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Username available",
                    tint = Success
                )
            }
        },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii,
            imeAction = imeAction
        ),
        keyboardActions = keyboardActions
    )
}
