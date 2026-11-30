package com.resepharian.app.feature.auth

import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resepharian.app.R
import com.resepharian.app.ui.theme.ResepHarianTheme

/**
 * Layar Lupa Kata Sandi S04 yang terhubung ke [ForgotPasswordViewModel].
 */
@Composable
fun ForgotPasswordScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ForgotPasswordViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    AuthUiMessageEffect(
        message = uiState.message,
        snackbarHostState = snackbarHostState,
        onMessageShown = viewModel::onMessageShown
    )

    ForgotPasswordContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onEmailChange = viewModel::onEmailChange,
        onSubmit = viewModel::submit,
        onNavigateBack = onNavigateBack,
        modifier = modifier
    )
}

/**
 * Tampilan stateless layar Lupa Kata Sandi S04.
 */
@Composable
internal fun ForgotPasswordContent(
    uiState: ForgotPasswordUiState,
    snackbarHostState: SnackbarHostState,
    onEmailChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    AuthScreenScaffold(
        title = stringResource(id = R.string.auth_forgot_password_title),
        isOnline = uiState.isOnline,
        snackbarHostState = snackbarHostState,
        modifier = modifier
    ) {
        Text(
            text = stringResource(id = R.string.auth_forgot_password_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        AuthEmailField(
            value = uiState.email,
            error = uiState.emailError,
            enabled = !uiState.isLoading,
            imeAction = ImeAction.Done,
            onValueChange = onEmailChange,
            onDone = onSubmit
        )
        if (uiState.isEmailSent) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(id = R.string.auth_forgot_password_sent),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
        AuthSubmitButton(
            text = stringResource(id = R.string.auth_forgot_password_button),
            isLoading = uiState.isLoading,
            onClick = onSubmit
        )
        TextButton(
            onClick = onNavigateBack,
            enabled = !uiState.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        ) {
            Text(text = stringResource(id = R.string.auth_forgot_password_back_link))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ForgotPasswordContentPreview() {
    ResepHarianTheme {
        ForgotPasswordContent(
            uiState = ForgotPasswordUiState(
                email = "budi@example.com",
                isEmailSent = true
            ),
            snackbarHostState = SnackbarHostState(),
            onEmailChange = {},
            onSubmit = {},
            onNavigateBack = {}
        )
    }
}
