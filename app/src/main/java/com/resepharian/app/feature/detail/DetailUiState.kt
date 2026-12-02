package com.resepharian.app.feature.detail

import androidx.annotation.StringRes
import com.resepharian.app.core.common.AppError
import com.resepharian.app.domain.model.Ingredient
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.model.RecipeSource

/**
 * Item bahan siap tampil pada layar Detail Resep S07.
 */
data class DetailIngredientItem(
    val name: String,
    val measure: String
)

/**
 * Data tampilan lengkap satu resep pada layar S07.
 */
data class DetailRecipeUi(
    val recipeKey: String,
    val title: String,
    val thumbUrl: String?,
    val category: String?,
    val area: String?,
    val ingredients: List<DetailIngredientItem>,
    val steps: List<String>,
    val youtubeUrl: String?,
    val showTheMealDbCredit: Boolean
)

/**
 * Status konten layar Detail Resep S07.
 */
sealed interface DetailContentState {
    data object Loading : DetailContentState
    data class Error(val error: AppError) : DetailContentState
    data class Success(val recipe: DetailRecipeUi) : DetailContentState
}

/**
 * Pesan satu kali tampil untuk snackbar pada layar Detail Resep S07.
 */
sealed interface DetailUiMessage {
    data class Resource(
        @param:StringRes val resId: Int,
        val showGoToShoppingAction: Boolean = false
    ) : DetailUiMessage
}

/**
 * State lengkap layar Detail Resep S07 yang diekspos oleh [DetailViewModel].
 */
data class DetailUiState(
    val contentState: DetailContentState = DetailContentState.Loading,
    val isFavorite: Boolean = false,
    val isFavoriteEnabled: Boolean = false,
    val isAddingToShopping: Boolean = false,
    val isOnline: Boolean = true,
    val message: DetailUiMessage? = null
)

/**
 * Mengubah daftar baris instruksi menjadi langkah bersih tanpa baris kosong.
 */
internal fun parseInstructionSteps(instructions: List<String>): List<String> =
    instructions
        .flatMap { it.replace("\r\n", "\n").split('\n') }
        .map { it.trim() }
        .filter { it.isNotEmpty() }

/**
 * Memetakan [Recipe] domain menjadi [DetailRecipeUi] untuk tampilan dasar S07.
 */
internal fun Recipe.toDetailUi(): DetailRecipeUi = DetailRecipeUi(
    recipeKey = recipeKey,
    title = titleId?.takeIf { it.isNotBlank() } ?: title,
    thumbUrl = thumbUrl?.trim()?.takeIf { it.isNotEmpty() },
    category = category?.trim()?.takeIf { it.isNotEmpty() },
    area = area?.trim()?.takeIf { it.isNotEmpty() },
    ingredients = ingredients.map { it.toDetailItem() },
    steps = parseInstructionSteps(instructionsId.ifEmpty { instructions }),
    youtubeUrl = youtubeUrl?.trim()?.takeIf { it.isNotEmpty() },
    showTheMealDbCredit = source == RecipeSource.API
)

private fun Ingredient.toDetailItem(): DetailIngredientItem = DetailIngredientItem(
    name = nameId?.takeIf { it.isNotBlank() } ?: name,
    measure = (measureId ?: measure).trim()
)
