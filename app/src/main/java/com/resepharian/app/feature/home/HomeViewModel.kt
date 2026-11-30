package com.resepharian.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.domain.usecase.GetAreas
import com.resepharian.app.domain.usecase.GetCategories
import com.resepharian.app.domain.usecase.GetRandomRecipe
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel layar Beranda (S05) yang memuat kategori, area, resep acak, serta status koneksi.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getCategories: GetCategories,
    private val getAreas: GetAreas,
    private val getRandomRecipe: GetRandomRecipe,
    private val connectivityObserver: ConnectivityObserver,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var categoriesJob: Job? = null
    private var areasJob: Job? = null
    private var randomRecipeJob: Job? = null

    init {
        observeConnectivity()
        loadCategories()
        loadAreas()
        loadRandomRecipe(navigateOnSuccess = false)
    }

    fun onSearchQueryChange(newQuery: String) {
        _uiState.update { it.copy(searchQuery = newQuery) }
    }

    fun retryCategories() {
        loadCategories()
    }

    fun retryAreas() {
        loadAreas()
    }

    fun retryRandomRecipe() {
        loadRandomRecipe(navigateOnSuccess = false)
    }

    fun pickRandomRecipe() {
        loadRandomRecipe(navigateOnSuccess = true)
    }

    fun onRandomRecipeNavigated() {
        _uiState.update { it.copy(randomRecipeNavigationKey = null) }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    private fun observeConnectivity() {
        viewModelScope.launch(dispatcherProvider.main) {
            connectivityObserver.isOnline.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }
    }

    private fun loadCategories() {
        categoriesJob?.cancel()
        categoriesJob = viewModelScope.launch(dispatcherProvider.main) {
            _uiState.update { it.copy(categoriesState = HomeSectionState.Loading) }
            val nextState = toListSectionState(getCategories())
            _uiState.update { it.copy(categoriesState = nextState) }
        }
    }

    private fun loadAreas() {
        areasJob?.cancel()
        areasJob = viewModelScope.launch(dispatcherProvider.main) {
            _uiState.update { it.copy(areasState = HomeSectionState.Loading) }
            val nextState = toListSectionState(getAreas())
            _uiState.update { it.copy(areasState = nextState) }
        }
    }

    private fun loadRandomRecipe(navigateOnSuccess: Boolean) {
        randomRecipeJob?.cancel()
        randomRecipeJob = viewModelScope.launch(dispatcherProvider.main) {
            _uiState.update { it.copy(randomRecipeState = HomeSectionState.Loading) }
            when (val result = getRandomRecipe()) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            randomRecipeState = HomeSectionState.Success(result.data),
                            randomRecipeNavigationKey = if (navigateOnSuccess) {
                                result.data.recipeKey
                            } else {
                                it.randomRecipeNavigationKey
                            }
                        )
                    }
                }

                is AppResult.Error -> {
                    val sectionState = if (result.error == AppError.NotFound) {
                        HomeSectionState.Empty
                    } else {
                        HomeSectionState.Error(result.error)
                    }
                    _uiState.update {
                        it.copy(
                            randomRecipeState = sectionState,
                            message = if (navigateOnSuccess) {
                                HomeUiMessage.Error(result.error)
                            } else {
                                it.message
                            }
                        )
                    }
                }
            }
        }
    }

    private fun toListSectionState(result: AppResult<List<String>>): HomeSectionState<List<String>> =
        when (result) {
            is AppResult.Success -> {
                if (result.data.isEmpty()) {
                    HomeSectionState.Empty
                } else {
                    HomeSectionState.Success(result.data)
                }
            }

            is AppResult.Error -> HomeSectionState.Error(result.error)
        }
}
