package com.resepharian.app.feature.search

import com.resepharian.app.core.common.AppError
import com.resepharian.app.domain.model.RecipeSummary

/**
 * Mode sumber data pada layar Daftar Resep (S06).
 */
enum class SearchResultMode {
    QUERY,
    CATEGORY,
    AREA
}

/**
 * Status konten daftar resep pada layar S06.
 */
sealed interface SearchResultContentState {
    data object Loading : SearchResultContentState
    data object Empty : SearchResultContentState
    data class Error(val error: AppError) : SearchResultContentState
    data class Success(val recipes: List<RecipeSummary>) : SearchResultContentState
}

/**
 * State lengkap untuk layar Daftar Resep S06 yang diekspos oleh [SearchResultViewModel].
 */
data class SearchResultUiState(
    val mode: SearchResultMode = SearchResultMode.QUERY,
    val query: String = "",
    val filterLabel: String = "",
    val contentState: SearchResultContentState = SearchResultContentState.Loading,
    val isOnline: Boolean = true
)
