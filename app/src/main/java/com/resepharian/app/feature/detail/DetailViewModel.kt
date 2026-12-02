package com.resepharian.app.feature.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resepharian.app.R
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.repository.RecipeRepository
import com.resepharian.app.domain.usecase.AddRecipeToShopping
import com.resepharian.app.domain.usecase.AddRecipeToShoppingResult
import com.resepharian.app.domain.usecase.ToggleFavorite
import com.resepharian.app.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel layar Detail Resep S07 dengan pola offline-first: mengamati Room sesuai sesi `uid` aktif,
 * lalu memanggil `refreshRecipeDetail` bila resep belum tersimpan secara lokal.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val recipeRepository: RecipeRepository,
    private val authRepository: AuthRepository,
    private val toggleFavorite: ToggleFavorite,
    private val addRecipeToShopping: AddRecipeToShopping,
    private val connectivityObserver: ConnectivityObserver,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    private var activeRecipeKey: String = ""
    private var observeJob: Job? = null
    private var favoriteObserveJob: Job? = null
    private var refreshJob: Job? = null
    private var hasAttemptedRefresh: Boolean = false

    init {
        observeConnectivity()
        observeSessionStatus()
        val initialKey = savedStateHandle.get<String>(Routes.ARG_RECIPE_KEY).orEmpty().trim()
        if (initialKey.isNotEmpty()) {
            startObserving(initialKey)
        } else {
            _uiState.update { it.copy(contentState = DetailContentState.Error(AppError.NotFound)) }
        }
    }

    fun ensureLoaded(recipeKey: String) {
        val trimmed = recipeKey.trim()
        if (trimmed.isNotEmpty() && trimmed != activeRecipeKey) {
            startObserving(trimmed)
        }
    }

    fun retry() {
        val key = activeRecipeKey
        if (key.isBlank()) {
            _uiState.update { it.copy(contentState = DetailContentState.Error(AppError.NotFound)) }
            return
        }
        triggerRefresh(key)
    }

    fun onToggleFavoriteClick() {
        val key = activeRecipeKey
        if (key.isBlank()) return
        viewModelScope.launch(dispatcherProvider.main) {
            when (val result = toggleFavorite(key)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isFavorite = result.data) }
                }

                is AppResult.Error -> {
                    val msg = if (result.error is AppError.Auth) {
                        DetailUiMessage.Resource(R.string.favorite_login_required)
                    } else {
                        DetailUiMessage.Resource(R.string.favorite_toggle_error)
                    }
                    _uiState.update { it.copy(message = msg) }
                }
            }
        }
    }

    fun onAddToShoppingClick() {
        val key = activeRecipeKey
        if (key.isBlank() || _uiState.value.isAddingToShopping) return
        _uiState.update { it.copy(isAddingToShopping = true) }
        viewModelScope.launch(dispatcherProvider.main) {
            val msg = when (val result = addRecipeToShopping(key)) {
                AddRecipeToShoppingResult.Added -> DetailUiMessage.Resource(
                    resId = R.string.detail_add_shopping_success,
                    showGoToShoppingAction = true
                )

                AddRecipeToShoppingResult.AlreadyAdded -> DetailUiMessage.Resource(
                    resId = R.string.detail_add_shopping_already_added,
                    showGoToShoppingAction = true
                )

                is AddRecipeToShoppingResult.Failure -> if (result.error is AppError.Auth) {
                    DetailUiMessage.Resource(R.string.detail_add_shopping_login_required)
                } else {
                    DetailUiMessage.Resource(R.string.detail_add_shopping_error)
                }
            }
            _uiState.update {
                it.copy(
                    isAddingToShopping = false,
                    message = msg
                )
            }
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    private fun observeSessionStatus() {
        viewModelScope.launch(dispatcherProvider.main) {
            authRepository.currentUid.collect { uid ->
                _uiState.update { it.copy(isFavoriteEnabled = !uid.isNullOrBlank()) }
            }
        }
    }

    private fun observeConnectivity() {
        viewModelScope.launch(dispatcherProvider.main) {
            connectivityObserver.isOnline.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }
    }

    private fun startObserving(recipeKey: String) {
        activeRecipeKey = recipeKey
        hasAttemptedRefresh = false
        observeJob?.cancel()
        favoriteObserveJob?.cancel()
        refreshJob?.cancel()
        _uiState.update { it.copy(contentState = DetailContentState.Loading) }

        favoriteObserveJob = viewModelScope.launch(dispatcherProvider.main) {
            toggleFavorite.observeIsFavorite(recipeKey).collect { favorite ->
                _uiState.update { it.copy(isFavorite = favorite) }
            }
        }

        observeJob = viewModelScope.launch(dispatcherProvider.main) {
            authRepository.currentUid
                .map { it?.trim().orEmpty() }
                .distinctUntilChanged()
                .flatMapLatest { activeUid ->
                    hasAttemptedRefresh = false
                    recipeRepository.observeRecipeDetail(recipeKey, uid = activeUid)
                }
                .collect { recipe ->
                    if (recipe != null) {
                        _uiState.update {
                            it.copy(contentState = DetailContentState.Success(recipe.toDetailUi()))
                        }
                    } else if (!hasAttemptedRefresh) {
                        hasAttemptedRefresh = true
                        triggerRefresh(recipeKey)
                    }
                }
        }
    }

    private fun triggerRefresh(recipeKey: String) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch(dispatcherProvider.main) {
            if (_uiState.value.contentState !is DetailContentState.Success) {
                _uiState.update { it.copy(contentState = DetailContentState.Loading) }
            }
            when (val result = recipeRepository.refreshRecipeDetail(recipeKey)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            contentState = DetailContentState.Success(result.data.toDetailUi())
                        )
                    }
                }

                is AppResult.Error -> {
                    if (_uiState.value.contentState !is DetailContentState.Success) {
                        _uiState.update {
                            it.copy(contentState = DetailContentState.Error(result.error))
                        }
                    }
                }
            }
        }
    }
}
