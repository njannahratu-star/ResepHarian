package com.resepharian.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Tujuan navigasi setelah layar Splash memeriksa status sesi pengguna.
 */
enum class SplashDestination {
    LOADING,
    HOME,
    LOGIN
}

/**
 * ViewModel layar Splash (S01) untuk menentukan arah navigasi berdasarkan [AuthRepository.currentUid].
 */
@HiltViewModel
class SplashViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val _destination = MutableStateFlow(SplashDestination.LOADING)
    val destination: StateFlow<SplashDestination> = _destination.asStateFlow()

    init {
        checkSession()
    }

    private fun checkSession() {
        viewModelScope.launch(dispatcherProvider.main) {
            val uid = authRepository.currentUid.first()
            _destination.value = if (!uid.isNullOrBlank()) {
                SplashDestination.HOME
            } else {
                SplashDestination.LOGIN
            }
        }
    }
}
