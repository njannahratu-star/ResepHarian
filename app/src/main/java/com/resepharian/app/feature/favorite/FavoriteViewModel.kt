package com.resepharian.app.feature.favorite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.domain.usecase.ObserveFavorites
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel layar Favorit S09 yang mengamati daftar favorit dari Room melalui [ObserveFavorites].
 */
@HiltViewModel
class FavoriteViewModel @Inject constructor(
    private val observeFavorites: ObserveFavorites,
    private val connectivityObserver: ConnectivityObserver,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(FavoriteUiState())
    val uiState: StateFlow<FavoriteUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(dispatcherProvider.main) {
            observeFavorites().collect { recipes ->
                val nextContent = if (recipes.isEmpty()) {
                    FavoriteContentState.Empty
                } else {
                    FavoriteContentState.Success(recipes)
                }
                _uiState.update { it.copy(contentState = nextContent) }
            }
        }
        viewModelScope.launch(dispatcherProvider.main) {
            observeFavorites.observeIsLoggedIn().collect { loggedIn ->
                _uiState.update { it.copy(isLoggedIn = loggedIn) }
            }
        }
        viewModelScope.launch(dispatcherProvider.main) {
            connectivityObserver.isOnline.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }
    }
}
