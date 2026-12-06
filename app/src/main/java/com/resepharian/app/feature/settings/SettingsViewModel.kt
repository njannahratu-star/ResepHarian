package com.resepharian.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resepharian.app.R
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.domain.usecase.DeleteAccountCredential
import com.resepharian.app.domain.usecase.DeleteAccountUseCase
import com.resepharian.app.domain.usecase.LogoutUseCase
import com.resepharian.app.feature.auth.GoogleSignInResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel layar Profil & Pengaturan S13 untuk mengelola logout dan hapus akun permanen.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val logoutUseCase: LogoutUseCase,
    private val deleteAccountUseCase: DeleteAccountUseCase,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(dispatcherProvider.main) {
            logoutUseCase.observeCurrentUser().collect { user ->
                _uiState.update { it.copy(user = user) }
            }
        }
    }

    fun onLogoutClick() {
        if (_uiState.value.isProcessing) return
        _uiState.update { it.copy(showLogoutDialog = true) }
    }

    fun dismissLogoutDialog() {
        _uiState.update { it.copy(showLogoutDialog = false) }
    }

    fun confirmLogout() {
        if (_uiState.value.isProcessing) return
        viewModelScope.launch(dispatcherProvider.main) {
            _uiState.update {
                it.copy(
                    showLogoutDialog = false,
                    isProcessing = true,
                    message = null
                )
            }
            when (val result = logoutUseCase()) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(isProcessing = false, shouldNavigateToLogin = true)
                    }
                }

                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isProcessing = false,
                            message = SettingsUiMessage.Error(result.error)
                        )
                    }
                }
            }
        }
    }

    fun onDeleteAccountClick() {
        if (_uiState.value.isProcessing) return
        viewModelScope.launch(dispatcherProvider.main) {
            val provider = deleteAccountUseCase.getAuthProviderType()
            _uiState.update {
                it.copy(
                    authProvider = provider,
                    showDeleteDialog = true,
                    reauthPassword = "",
                    reauthPasswordError = false,
                    isPasswordVisible = false
                )
            }
        }
    }

    fun dismissDeleteDialog() {
        _uiState.update {
            it.copy(
                showDeleteDialog = false,
                reauthPassword = "",
                reauthPasswordError = false,
                isPasswordVisible = false
            )
        }
    }

    fun onReauthPasswordChange(password: String) {
        _uiState.update { it.copy(reauthPassword = password, reauthPasswordError = false) }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun confirmDeleteWithPassword() {
        val current = _uiState.value
        if (current.isProcessing) return
        if (current.reauthPassword.isEmpty()) {
            _uiState.update { it.copy(reauthPasswordError = true) }
            return
        }

        val email = current.user?.email.orEmpty()
        executeDeleteAccount(
            DeleteAccountCredential.EmailPassword(
                email = email,
                password = current.reauthPassword
            )
        )
    }

    fun confirmDeleteWithGoogle(fetchGoogleCredential: suspend () -> GoogleSignInResult) {
        if (_uiState.value.isProcessing) return
        viewModelScope.launch(dispatcherProvider.main) {
            _uiState.update {
                it.copy(
                    showDeleteDialog = false,
                    isProcessing = true,
                    message = null
                )
            }
            when (val tokenResult = fetchGoogleCredential()) {
                is GoogleSignInResult.Success -> {
                    performDeleteAccount(DeleteAccountCredential.Google(tokenResult.idToken))
                }

                GoogleSignInResult.Cancelled -> {
                    _uiState.update {
                        it.copy(
                            isProcessing = false,
                            message = SettingsUiMessage.Resource(
                                R.string.settings_google_reauth_cancelled
                            )
                        )
                    }
                }

                GoogleSignInResult.NoCredential -> {
                    _uiState.update {
                        it.copy(
                            isProcessing = false,
                            message = SettingsUiMessage.Resource(
                                R.string.settings_google_reauth_no_credential
                            )
                        )
                    }
                }

                is GoogleSignInResult.Failed -> {
                    _uiState.update {
                        it.copy(
                            isProcessing = false,
                            message = SettingsUiMessage.Resource(
                                R.string.settings_google_reauth_failed
                            )
                        )
                    }
                }
            }
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    fun onPrivacyPolicyOpenFailed() {
        _uiState.update {
            it.copy(
                message = SettingsUiMessage.Resource(
                    R.string.settings_privacy_policy_open_failed
                )
            )
        }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(shouldNavigateToLogin = false) }
    }

    private fun executeDeleteAccount(credential: DeleteAccountCredential) {
        viewModelScope.launch(dispatcherProvider.main) {
            _uiState.update {
                it.copy(
                    showDeleteDialog = false,
                    reauthPassword = "",
                    reauthPasswordError = false,
                    isProcessing = true,
                    message = null
                )
            }
            performDeleteAccount(credential)
        }
    }

    private suspend fun performDeleteAccount(credential: DeleteAccountCredential) {
        when (val result = deleteAccountUseCase(credential)) {
            is AppResult.Success -> {
                _uiState.update {
                    it.copy(isProcessing = false, shouldNavigateToLogin = true)
                }
            }

            is AppResult.Error -> {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        message = SettingsUiMessage.Error(result.error)
                    )
                }
            }
        }
    }
}
