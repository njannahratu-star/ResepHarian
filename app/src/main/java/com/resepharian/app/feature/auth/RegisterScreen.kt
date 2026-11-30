package com.resepharian.app.feature.auth

import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resepharian.app.R
import com.resepharian.app.ui.theme.ResepHarianTheme

/**
 * Layar Daftar Akun S03 yang terhubung ke [RegisterViewModel].
 */
@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    onNavigateBackToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RegisterViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.isRegisterSuccess) {
        if (uiState.isRegisterSuccess) {
            onRegisterSuccess()
            viewModel.onNavigationHandled()
        }
    }

    AuthUiMessageEffect(
        message = uiState.message,
        snackbarHostState = snackbarHostState,
        onMessageShown = viewModel::onMessageShown
    )

    RegisterContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onDisplayNameChange = viewModel::onDisplayNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
        onSubmit = viewModel::submit,
        onNavigateBackToLogin = onNavigateBackToLogin,
        modifier = modifier
    )
}

/**
 * Tampilan stateless layar Daftar Akun S03.
 */
@Composable
internal fun RegisterContent(
    uiState: RegisterUiState,
    snackbarHostState: SnackbarHostState,
    onDisplayNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmit: () -> Unit,
    onNavigateBackToLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    AuthScreenScaffold(
        title = stringResource(id = R.string.auth_register_title),
        isOnline = uiState.isOnline,
        snackbarHostState = snackbarHostState,
        modifier = modifier
    ) {
        OutlinedTextField(
            value = uiState.displayName,
            onValueChange = onDisplayNameChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = !uiState.isLoading,
            singleLine = true,
            label = { Text(text = stringResource(id = R.string.auth_display_name_label)) },
            placeholder = {
                Text(text = stringResource(id = R.string.auth_display_name_placeholder))
            },
            isError = uiState.displayNameError != null,
            supportingText = uiState.displayNameError?.let { err ->
                { Text(text = stringResource(id = err.toAuthStringRes())) }
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            )
        )
        AuthEmailField(
            value = uiState.email,
            error = uiState.emailError,
            enabled = !uiState.isLoading,
            imeAction = ImeAction.Next,
            onValueChange = onEmailChange
        )
        AuthPasswordField(
            value = uiState.password,
            error = uiState.passwordError,
            isVisible = uiState.isPasswordVisible,
            enabled = !uiState.isLoading,
            onValueChange = onPasswordChange,
            onToggleVisibility = onTogglePasswordVisibility,
            onDone = onSubmit
        )
        AuthSubmitButton(
            text = stringResource(id = R.string.auth_register_button),
            isLoading = uiState.isLoading,
            onClick = onSubmit
        )
        TextButton(
            onClick = onNavigateBackToLogin,
            enabled = !uiState.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        ) {
            Text(text = stringResource(id = R.string.auth_register_login_link))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RegisterContentPreview() {
    ResepHarianTheme {
        RegisterContent(
            uiState = RegisterUiState(displayName = "Sari", email = "sari@example.com"),
            snackbarHostState = SnackbarHostState(),
            onDisplayNameChange = {},
            onEmailChange = {},
            onPasswordChange = {},
            onTogglePasswordVisibility = {},
            onSubmit = {},
            onNavigateBackToLogin = {}
        )
    }
}
