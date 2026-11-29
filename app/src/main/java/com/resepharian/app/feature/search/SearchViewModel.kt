package com.resepharian.app.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.domain.model.RecipeSummary
import com.resepharian.app.domain.usecase.FilterByArea
import com.resepharian.app.domain.usecase.FilterByCategory
import com.resepharian.app.domain.usecase.SearchRecipes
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel pencarian dan filter resep dengan debounce 400 ms dan pemantau status offline.
 */
@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchRecipes: SearchRecipes,
    private val filterByCategory: FilterByCategory,
    private val filterByArea: FilterByArea,
    private val connectivityObserver: ConnectivityObserver,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private val queryFlow = MutableStateFlow<String?>(null)
    private var activeFilterAction: (suspend () -> AppResult<List<RecipeSummary>>)? = null
    private var filterJob: Job? = null

    init {
        observeConnectivity()
        observeSearchQuery()
    }

    fun onQueryChange(newQuery: String) {
        activeFilterAction = null
        filterJob?.cancel()
        val trimmed = newQuery.trim()
        _uiState.update { current ->
            current.copy(
                query = newQuery,
                resultState = if (trimmed.length < SearchRecipes.MIN_QUERY_LENGTH) {
                    SearchResultState.Idle
                } else {
                    current.resultState
                }
            )
        }
        queryFlow.value = newQuery
    }

    fun filterCategory(category: String) {
        val action: suspend () -> AppResult<List<RecipeSummary>> = { filterByCategory(category) }
        activeFilterAction = action
        runFilter(action)
    }

    fun filterArea(area: String) {
        val action: suspend () -> AppResult<List<RecipeSummary>> = { filterByArea(area) }
        activeFilterAction = action
        runFilter(action)
    }

    fun retry() {
        val filterAction = activeFilterAction
        if (filterAction != null) {
            runFilter(filterAction)
            return
        }
        val trimmed = _uiState.value.query.trim()
        if (trimmed.length >= SearchRecipes.MIN_QUERY_LENGTH) {
            filterJob?.cancel()
            filterJob = viewModelScope.launch(dispatcherProvider.main) {
                executeSearch(trimmed)
            }
        }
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

    private fun observeSearchQuery() {
        viewModelScope.launch(dispatcherProvider.main) {
            queryFlow
                .filterNotNull()
                .map { it.trim() }
                .distinctUntilChanged()
                .debounce(DEBOUNCE_MILLIS)
                .collectLatest { trimmed ->
                    if (trimmed.length < SearchRecipes.MIN_QUERY_LENGTH) {
                        _uiState.update { it.copy(resultState = SearchResultState.Idle) }
                    } else {
                        executeSearch(trimmed)
                    }
                }
        }
    }

    private suspend fun executeSearch(query: String) {
        _uiState.update { it.copy(resultState = SearchResultState.Loading) }
        when (val result = searchRecipes(query)) {
            is AppResult.Success -> {
                val nextState = if (result.data.isEmpty()) {
                    SearchResultState.Empty
                } else {
                    SearchResultState.Success(result.data)
                }
                _uiState.update { it.copy(resultState = nextState) }
            }

            is AppResult.Error -> {
                val localResults = searchRecipes.observeLocal(query).first()
                _uiState.update {
                    it.copy(
                        resultState = SearchResultState.Error(
                            error = result.error,
                            localRecipes = localResults
                        ),
                        message = UiMessage.Error(result.error)
                    )
                }
            }
        }
    }

    private fun runFilter(action: suspend () -> AppResult<List<RecipeSummary>>) {
        filterJob?.cancel()
        filterJob = viewModelScope.launch(dispatcherProvider.main) {
            _uiState.update { it.copy(resultState = SearchResultState.Loading) }
            when (val result = action()) {
                is AppResult.Success -> {
                    val nextState = if (result.data.isEmpty()) {
                        SearchResultState.Empty
                    } else {
                        SearchResultState.Success(result.data)
                    }
                    _uiState.update { it.copy(resultState = nextState) }
                }

                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            resultState = SearchResultState.Error(error = result.error),
                            message = UiMessage.Error(result.error)
                        )
                    }
                }
            }
        }
    }

    companion object {
        const val DEBOUNCE_MILLIS = 400L
    }
}
