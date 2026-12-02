package com.resepharian.app.feature.favorite

import androidx.annotation.StringRes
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
 * Pesan satu kali tampil untuk snackbar pada layar Favorit S09.
 */
sealed interface FavoriteUiMessage {
    data class BatchAddSummary(
        val addedCount: Int,
        val alreadyAddedCount: Int,
        val failedCount: Int
    ) : FavoriteUiMessage

    data class Resource(@param:StringRes val resId: Int) : FavoriteUiMessage
}

/**
 * State lengkap layar Favorit S09 yang diekspos oleh [FavoriteViewModel].
 */
data class FavoriteUiState(
    val contentState: FavoriteContentState = FavoriteContentState.Loading,
    val isOnline: Boolean = true,
    val isLoggedIn: Boolean = true,
    val isSelectionMode: Boolean = false,
    val selectedRecipeKeys: Set<String> = emptySet(),
    val isAddingSelected: Boolean = false,
    val message: FavoriteUiMessage? = null
)
