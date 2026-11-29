package com.resepharian.app.feature.search

import com.resepharian.app.core.common.AppError
import com.resepharian.app.domain.model.RecipeSummary

/**
 * Pesan satu kali tampil untuk snackbar atau notifikasi sementara pada UI.
 */
sealed interface UiMessage {
    data class Error(val error: AppError) : UiMessage
    data class Text(val value: String) : UiMessage
}

/**
 * Status hasil pencarian/filter resep pada layar pencarian.
 */
sealed interface SearchResultState {
    data object Idle : SearchResultState
    data object Loading : SearchResultState
    data class Success(val recipes: List<RecipeSummary>) : SearchResultState
    data object Empty : SearchResultState
    data class Error(
        val error: AppError,
        val localRecipes: List<RecipeSummary> = emptyList()
    ) : SearchResultState
}

/**
 * State lengkap untuk [SearchViewModel] yang diekspos sebagai `StateFlow`.
 */
data class SearchUiState(
    val query: String = "",
    val resultState: SearchResultState = SearchResultState.Idle,
    val isOnline: Boolean = true,
    val message: UiMessage? = null
)
