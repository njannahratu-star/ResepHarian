package com.resepharian.app.feature.favorite

import com.resepharian.app.domain.model.Recipe

/**
 * Status konten layar Favorit S09.
 */
sealed interface FavoriteContentState {
    data object Loading : FavoriteContentState
    data object Empty : FavoriteContentState
    data class Success(val recipes: List<Recipe>) : FavoriteContentState
}

/**
 * State lengkap layar Favorit S09 yang diekspos oleh [FavoriteViewModel].
 */
data class FavoriteUiState(
    val contentState: FavoriteContentState = FavoriteContentState.Loading,
    val isOnline: Boolean = true,
    val isLoggedIn: Boolean = true
)
