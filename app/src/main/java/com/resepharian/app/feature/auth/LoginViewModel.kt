package com.resepharian.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resepharian.app.R
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.core.util.Validators
import com.resepharian.app.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel layar Login S02 yang memvalidasi email dan password lalu memanggil [AuthRepository].
 */
@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val connectivityObserver: ConnectivityObserver,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(dispatcherProvider.main) {
            connectivityObserver.isOnline.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }
    }

    fun onEmailChange(newEmail: String) {
        _uiState.update { it.copy(email = newEmail, emailError = null) }
    }

    fun onPasswordChange(newPassword: String) {
        _uiState.update { it.copy(password = newPassword, passwordError = null) }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun submit() {
        val current = _uiState.value
        if (current.isLoading) return

        val emailError = Validators.validateEmail(current.email)
        val passwordError = Validators.validatePassword(current.password)
        if (emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(emailError = emailError, passwordError = passwordError)
            }
            return
        }

        viewModelScope.launch(dispatcherProvider.main) {
            _uiState.update { it.copy(isLoading = true, message = null) }
            when (val result = authRepository.signInWithEmail(current.email.trim(), current.password)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(isLoading = false, isLoginSuccess = true)
                    }
                }

                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            message = UiMessage.Error(result.error)
                        )
                    }
                }
            }
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    fun signInWithGoogle(fetchGoogleCredential: suspend () -> GoogleSignInResult) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch(dispatcherProvider.main) {
            _uiState.update { it.copy(isLoading = true, message = null) }
            when (val tokenResult = fetchGoogleCredential()) {
                is GoogleSignInResult.Success -> {
                    when (val authResult = authRepository.signInWithGoogle(tokenResult.idToken)) {
                        is AppResult.Success -> {
                            _uiState.update {
                                it.copy(isLoading = false, isLoginSuccess = true)
                            }
                        }

                        is AppResult.Error -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    message = UiMessage.Error(authResult.error)
                                )
                            }
                        }
                    }
                }

                GoogleSignInResult.Cancelled -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            message = UiMessage.Resource(R.string.auth_google_cancelled)
                        )
                    }
                }

                GoogleSignInResult.NoCredential -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            message = UiMessage.Resource(R.string.auth_google_no_credential)
                        )
                    }
                }

                is GoogleSignInResult.Failed -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            message = UiMessage.Resource(R.string.auth_google_failed)
                        )
                    }
                }
            }
        }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(isLoginSuccess = false) }
    }
}
