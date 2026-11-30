package com.resepharian.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
 * ViewModel layar Daftar Akun S03 yang memvalidasi nama tampilan, email, dan kata sandi
 * lalu mendaftarkan pengguna lewat [AuthRepository].
 */
@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val connectivityObserver: ConnectivityObserver,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(dispatcherProvider.main) {
            connectivityObserver.isOnline.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }
    }

    fun onDisplayNameChange(newName: String) {
        _uiState.update { it.copy(displayName = newName, displayNameError = null) }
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

        val nameError = Validators.validateDisplayName(current.displayName)
        val emailError = Validators.validateEmail(current.email)
        val passwordError = Validators.validatePassword(current.password)
        if (nameError != null || emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(
                    displayNameError = nameError,
                    emailError = emailError,
                    passwordError = passwordError
                )
            }
            return
        }

        viewModelScope.launch(dispatcherProvider.main) {
            _uiState.update { it.copy(isLoading = true, message = null) }
            val result = authRepository.registerWithEmail(
                displayName = current.displayName.trim(),
                email = current.email.trim(),
                password = current.password
            )
            when (result) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(isLoading = false, isRegisterSuccess = true)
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

    fun onNavigationHandled() {
        _uiState.update { it.copy(isRegisterSuccess = false) }
    }
}
