package com.resepharian.app.feature.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.domain.model.RecipeSummary
import com.resepharian.app.domain.usecase.FilterByArea
import com.resepharian.app.domain.usecase.FilterByCategory
import com.resepharian.app.domain.usecase.SearchRecipes
import com.resepharian.app.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel layar Daftar Resep (S06) yang memuat hasil kata kunci, kategori, atau area.
 */
@OptIn(FlowPreview::class)
@HiltViewModel
class SearchResultViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val searchRecipes: SearchRecipes,
    private val filterByCategory: FilterByCategory,
    private val filterByArea: FilterByArea,
    private val connectivityObserver: ConnectivityObserver,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchResultUiState())
    val uiState: StateFlow<SearchResultUiState> = _uiState.asStateFlow()

    private val queryInputFlow = MutableStateFlow<String?>(null)
    private var loadJob: Job? = null

    init {
        observeConnectivity()
        observeQueryInput()
        loadInitialArguments(
            query = savedStateHandle.get<String>(Routes.ARG_QUERY),
            category = savedStateHandle.get<String>(Routes.ARG_CATEGORY),
            area = savedStateHandle.get<String>(Routes.ARG_AREA)
        )
    }

    fun onQueryChange(newQuery: String) {
        val trimmed = newQuery.trim()
        _uiState.update {
            it.copy(
                mode = SearchResultMode.QUERY,
                query = newQuery,
                filterLabel = trimmed
            )
        }
        queryInputFlow.value = newQuery
    }

    fun onSearchSubmit() {
        val trimmed = _uiState.value.query.trim()
        _uiState.update {
            it.copy(
                mode = SearchResultMode.QUERY,
                filterLabel = trimmed
            )
        }
        loadByQuery(trimmed)
    }

    fun retry() {
        val state = _uiState.value
        when (state.mode) {
            SearchResultMode.QUERY -> loadByQuery(state.query.trim())
            SearchResultMode.CATEGORY -> loadByCategory(state.filterLabel)
            SearchResultMode.AREA -> loadByArea(state.filterLabel)
        }
    }

    private fun loadInitialArguments(
        query: String?,
        category: String?,
        area: String?
    ) {
        val trimmedQuery = query?.trim().orEmpty()
        val trimmedCategory = category?.trim().orEmpty()
        val trimmedArea = area?.trim().orEmpty()

        when {
            trimmedQuery.isNotEmpty() -> {
                _uiState.update {
                    it.copy(
                        mode = SearchResultMode.QUERY,
                        query = trimmedQuery,
                        filterLabel = trimmedQuery
                    )
                }
                loadByQuery(trimmedQuery)
            }

            trimmedCategory.isNotEmpty() -> {
                _uiState.update {
                    it.copy(
                        mode = SearchResultMode.CATEGORY,
                        filterLabel = trimmedCategory
                    )
                }
                loadByCategory(trimmedCategory)
            }

            trimmedArea.isNotEmpty() -> {
                _uiState.update {
                    it.copy(
                        mode = SearchResultMode.AREA,
                        filterLabel = trimmedArea
                    )
                }
                loadByArea(trimmedArea)
            }

            else -> {
                _uiState.update {
                    it.copy(
                        mode = SearchResultMode.QUERY,
                        contentState = SearchResultContentState.Empty
                    )
                }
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

    private fun observeQueryInput() {
        viewModelScope.launch(dispatcherProvider.main) {
            queryInputFlow
                .filterNotNull()
                .map { it.trim() }
                .distinctUntilChanged()
                .debounce(DEBOUNCE_MILLIS)
                .collectLatest { trimmed ->
                    if (trimmed.length < SearchRecipes.MIN_QUERY_LENGTH) {
                        loadJob?.cancel()
                        _uiState.update { it.copy(contentState = SearchResultContentState.Empty) }
                    } else {
                        executeLoad { searchRecipes(trimmed) }
                    }
                }
        }
    }

    private fun loadByQuery(trimmedQuery: String) {
        if (trimmedQuery.length < SearchRecipes.MIN_QUERY_LENGTH) {
            loadJob?.cancel()
            _uiState.update { it.copy(contentState = SearchResultContentState.Empty) }
            return
        }
        runLoad { searchRecipes(trimmedQuery) }
    }

    private fun loadByCategory(category: String) {
        if (category.isBlank()) {
            _uiState.update { it.copy(contentState = SearchResultContentState.Empty) }
            return
        }
        runLoad { filterByCategory(category) }
    }

    private fun loadByArea(area: String) {
        if (area.isBlank()) {
            _uiState.update { it.copy(contentState = SearchResultContentState.Empty) }
            return
        }
        runLoad { filterByArea(area) }
    }

    private fun runLoad(action: suspend () -> AppResult<List<RecipeSummary>>) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch(dispatcherProvider.main) {
            executeLoad(action)
        }
    }

    private suspend fun executeLoad(action: suspend () -> AppResult<List<RecipeSummary>>) {
        _uiState.update { it.copy(contentState = SearchResultContentState.Loading) }
        val nextContent = when (val result = action()) {
            is AppResult.Success -> {
                if (result.data.isEmpty()) {
                    SearchResultContentState.Empty
                } else {
                    SearchResultContentState.Success(result.data)
                }
            }

            is AppResult.Error -> SearchResultContentState.Error(result.error)
        }
        _uiState.update { it.copy(contentState = nextContent) }
    }

    companion object {
        const val DEBOUNCE_MILLIS = 400L
    }
}
