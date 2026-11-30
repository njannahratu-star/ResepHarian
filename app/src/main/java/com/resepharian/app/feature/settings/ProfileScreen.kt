package com.resepharian.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resepharian.app.R
import com.resepharian.app.domain.model.UserProfile
import com.resepharian.app.domain.usecase.AuthProviderType
import com.resepharian.app.feature.auth.GoogleSignInHelper
import com.resepharian.app.ui.components.LoadingView
import com.resepharian.app.ui.theme.ResepHarianTheme

/**
 * Layar Profil & Pengaturan S13 versi minimal yang terhubung ke [SettingsViewModel].
 */
@Composable
fun ProfileScreen(
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val googleSignInHelper = remember { GoogleSignInHelper() }

    LaunchedEffect(uiState.shouldNavigateToLogin) {
        if (uiState.shouldNavigateToLogin) {
            onNavigateToLogin()
            viewModel.onNavigationHandled()
        }
    }

    LaunchedEffect(uiState.message) {
        val current = uiState.message ?: return@LaunchedEffect
        val text = when (current) {
            is SettingsUiMessage.Error -> context.getString(current.error.toSettingsStringRes())
            is SettingsUiMessage.Resource -> context.getString(current.resId)
        }
        snackbarHostState.showSnackbar(text)
        viewModel.onMessageShown()
    }

    ProfileContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onLogoutClick = viewModel::onLogoutClick,
        onDismissLogoutDialog = viewModel::dismissLogoutDialog,
        onConfirmLogout = viewModel::confirmLogout,
        onDeleteAccountClick = viewModel::onDeleteAccountClick,
        onDismissDeleteDialog = viewModel::dismissDeleteDialog,
        onReauthPasswordChange = viewModel::onReauthPasswordChange,
        onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
        onConfirmDeleteWithPassword = viewModel::confirmDeleteWithPassword,
        onConfirmDeleteWithGoogle = {
            viewModel.confirmDeleteWithGoogle { googleSignInHelper.signIn(context) }
        },
        modifier = modifier
    )
}

/**
 * Tampilan stateless layar Profil & Pengaturan S13 versi minimal.
 */
@Composable
internal fun ProfileContent(
    uiState: SettingsUiState,
    snackbarHostState: SnackbarHostState,
    onLogoutClick: () -> Unit,
    onDismissLogoutDialog: () -> Unit,
    onConfirmLogout: () -> Unit,
    onDeleteAccountClick: () -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onReauthPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onConfirmDeleteWithPassword: () -> Unit,
    onConfirmDeleteWithGoogle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (uiState.isProcessing) {
            LoadingView(
                message = stringResource(id = R.string.settings_processing_message),
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.settings_profile_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val name = uiState.user?.displayName?.takeIf { it.isNotBlank() }
                            ?: stringResource(id = R.string.settings_default_display_name)
                        val email = uiState.user?.email?.takeIf { it.isNotBlank() }
                            ?: stringResource(id = R.string.settings_no_email)
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onLogoutClick,
                    enabled = !uiState.isProcessing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.settings_logout_button),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Button(
                    onClick = onDeleteAccountClick,
                    enabled = !uiState.isProcessing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.settings_delete_account_button),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        if (uiState.showLogoutDialog) {
            AlertDialog(
                onDismissRequest = onDismissLogoutDialog,
                title = { Text(text = stringResource(id = R.string.settings_logout_dialog_title)) },
                text = { Text(text = stringResource(id = R.string.settings_logout_dialog_message)) },
                confirmButton = {
                    TextButton(
                        onClick = onConfirmLogout,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Text(text = stringResource(id = R.string.settings_logout_confirm))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = onDismissLogoutDialog,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Text(text = stringResource(id = R.string.settings_cancel_button))
                    }
                }
            )
        }

        if (uiState.showDeleteDialog) {
            DeleteAccountReauthDialog(
                uiState = uiState,
                onDismiss = onDismissDeleteDialog,
                onReauthPasswordChange = onReauthPasswordChange,
                onTogglePasswordVisibility = onTogglePasswordVisibility,
                onConfirmPassword = onConfirmDeleteWithPassword,
                onConfirmGoogle = onConfirmDeleteWithGoogle
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun DeleteAccountReauthDialog(
    uiState: SettingsUiState,
    onDismiss: () -> Unit,
    onReauthPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onConfirmPassword: () -> Unit,
    onConfirmGoogle: () -> Unit
) {
    val supportsPassword = uiState.authProvider == AuthProviderType.EMAIL_PASSWORD ||
        uiState.authProvider == AuthProviderType.BOTH
    val supportsGoogle = uiState.authProvider == AuthProviderType.GOOGLE ||
        uiState.authProvider == AuthProviderType.BOTH

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.settings_delete_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(id = R.string.settings_delete_dialog_message),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (supportsPassword) {
                    OutlinedTextField(
                        value = uiState.reauthPassword,
                        onValueChange = onReauthPasswordChange,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text(text = stringResource(id = R.string.settings_reauth_password_label))
                        },
                        placeholder = {
                            Text(
                                text = stringResource(
                                    id = R.string.settings_reauth_password_placeholder
                                )
                            )
                        },
                        visualTransformation = if (uiState.isPasswordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            TextButton(
                                onClick = onTogglePasswordVisibility,
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        id = if (uiState.isPasswordVisible) {
                                            R.string.settings_reauth_hide_password
                                        } else {
                                            R.string.settings_reauth_show_password
                                        }
                                    ),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        },
                        isError = uiState.reauthPasswordError,
                        supportingText = if (uiState.reauthPasswordError) {
                            { Text(text = stringResource(id = R.string.settings_reauth_password_empty)) }
                        } else {
                            null
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        )
                    )
                }
                if (supportsGoogle) {
                    OutlinedButton(
                        onClick = onConfirmGoogle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Text(text = stringResource(id = R.string.settings_delete_confirm_google))
                    }
                }
            }
        },
        confirmButton = {
            if (supportsPassword) {
                TextButton(
                    onClick = onConfirmPassword,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.settings_delete_confirm_password),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(text = stringResource(id = R.string.settings_cancel_button))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun ProfileContentPreview() {
    ResepHarianTheme {
        ProfileContent(
            uiState = SettingsUiState(
                user = UserProfile(
                    uid = "uid-1",
                    displayName = "Sari Dewi",
                    email = "sari@example.com"
                )
            ),
            snackbarHostState = SnackbarHostState(),
            onLogoutClick = {},
            onDismissLogoutDialog = {},
            onConfirmLogout = {},
            onDeleteAccountClick = {},
            onDismissDeleteDialog = {},
            onReauthPasswordChange = {},
            onTogglePasswordVisibility = {},
            onConfirmDeleteWithPassword = {},
            onConfirmDeleteWithGoogle = {}
        )
    }
}
