package com.resepharian.app.feature.home

import com.resepharian.app.core.common.AppError
import com.resepharian.app.domain.model.Recipe

/**
 * Status umum untuk setiap bagian konten pada layar Beranda.
 */
sealed interface HomeSectionState<out T> {
    data object Loading : HomeSectionState<Nothing>
    data object Empty : HomeSectionState<Nothing>
    data class Error(val error: AppError) : HomeSectionState<Nothing>
    data class Success<T>(val data: T) : HomeSectionState<T>
}

/**
 * Pesan satu kali tampil pada layar Beranda.
 */
sealed interface HomeUiMessage {
    data class Error(val error: AppError) : HomeUiMessage
}

/**
 * State lengkap untuk layar Beranda (S05) yang diekspos oleh [HomeViewModel].
 */
data class HomeUiState(
    val searchQuery: String = "",
    val categoriesState: HomeSectionState<List<String>> = HomeSectionState.Loading,
    val areasState: HomeSectionState<List<String>> = HomeSectionState.Loading,
    val randomRecipeState: HomeSectionState<Recipe> = HomeSectionState.Loading,
    val randomRecipeNavigationKey: String? = null,
    val isOnline: Boolean = true,
    val message: HomeUiMessage? = null
)
