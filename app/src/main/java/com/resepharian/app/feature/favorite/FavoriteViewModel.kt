package com.resepharian.app.feature.favorite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resepharian.app.R
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.domain.usecase.AddRecipeToShopping
import com.resepharian.app.domain.usecase.AddRecipeToShoppingResult
import com.resepharian.app.domain.usecase.ObserveFavorites
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel layar Favorit S09 yang mengamati daftar favorit dari Room melalui [ObserveFavorites]
 * dan mendukung penambahan beberapa resep sekaligus ke daftar belanja melalui [AddRecipeToShopping].
 */
@HiltViewModel
class FavoriteViewModel @Inject constructor(
    private val observeFavorites: ObserveFavorites,
    private val addRecipeToShopping: AddRecipeToShopping,
    private val connectivityObserver: ConnectivityObserver,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(FavoriteUiState())
    val uiState: StateFlow<FavoriteUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(dispatcherProvider.main) {
            observeFavorites().collect { recipes ->
                val availableKeys = recipes.map { it.recipeKey }.toSet()
                val nextContent = if (recipes.isEmpty()) {
                    FavoriteContentState.Empty
                } else {
                    FavoriteContentState.Success(recipes)
                }
                _uiState.update { state ->
                    val filteredSelection = state.selectedRecipeKeys.intersect(availableKeys)
                    state.copy(
                        contentState = nextContent,
                        isSelectionMode = if (recipes.isEmpty()) false else state.isSelectionMode,
                        selectedRecipeKeys = if (recipes.isEmpty()) emptySet() else filteredSelection
                    )
                }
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

    fun onEnterSelectionMode(initialRecipeKey: String? = null) {
        _uiState.update { state ->
            val nextSelected = if (initialRecipeKey.isNullOrBlank()) {
                state.selectedRecipeKeys
            } else {
                state.selectedRecipeKeys + initialRecipeKey
            }
            state.copy(
                isSelectionMode = true,
                selectedRecipeKeys = nextSelected
            )
        }
    }

    fun onExitSelectionMode() {
        _uiState.update {
            it.copy(
                isSelectionMode = false,
                selectedRecipeKeys = emptySet()
            )
        }
    }

    fun onToggleSelectRecipe(recipeKey: String) {
        _uiState.update { state ->
            val nextSelected = if (recipeKey in state.selectedRecipeKeys) {
                state.selectedRecipeKeys - recipeKey
            } else {
                state.selectedRecipeKeys + recipeKey
            }
            state.copy(
                isSelectionMode = true,
                selectedRecipeKeys = nextSelected
            )
        }
    }

    fun onAddSelectedToShopping() {
        val currentState = _uiState.value
        if (currentState.isAddingSelected) return
        val keys = currentState.selectedRecipeKeys.toList()
        if (keys.isEmpty()) {
            _uiState.update {
                it.copy(message = FavoriteUiMessage.Resource(R.string.favorite_select_empty_selection))
            }
            return
        }

        _uiState.update { it.copy(isAddingSelected = true) }
        viewModelScope.launch(dispatcherProvider.main) {
            var added = 0
            var alreadyAdded = 0
            var failed = 0
            var hasAuthError = false

            keys.forEach { recipeKey ->
                when (val result = addRecipeToShopping(recipeKey)) {
                    AddRecipeToShoppingResult.Added -> added++
                    AddRecipeToShoppingResult.AlreadyAdded -> alreadyAdded++
                    is AddRecipeToShoppingResult.Failure -> {
                        failed++
                        if (result.error is AppError.Auth) {
                            hasAuthError = true
                        }
                    }
                }
            }

            val summaryMessage = if (hasAuthError && added == 0 && alreadyAdded == 0) {
                FavoriteUiMessage.Resource(R.string.favorite_select_login_required)
            } else {
                FavoriteUiMessage.BatchAddSummary(
                    addedCount = added,
                    alreadyAddedCount = alreadyAdded,
                    failedCount = failed
                )
            }

            _uiState.update {
                it.copy(
                    isSelectionMode = false,
                    selectedRecipeKeys = emptySet(),
                    isAddingSelected = false,
                    message = summaryMessage
                )
            }
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }
}
