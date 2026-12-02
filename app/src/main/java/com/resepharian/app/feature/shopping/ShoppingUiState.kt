package com.resepharian.app.feature.shopping

import androidx.annotation.StringRes
import com.resepharian.app.core.util.ShoppingTextFormatter
import com.resepharian.app.domain.model.ShoppingItem
import com.resepharian.app.domain.usecase.ShoppingRecipeInfo

/**
 * Representasi item belanja siap tampil pada layar S10.
 */
data class ShoppingItemUi(
    val id: String,
    val displayName: String,
    val formattedMeasures: String,
    val isChecked: Boolean
)

/**
 * Representasi resep yang masuk ke daftar belanja pada layar S10.
 */
data class ShoppingRecipeUi(
    val id: String,
    val recipeKey: String,
    val title: String,
    val multiplier: Double
)

/**
 * Status konten daftar belanja S10.
 */
sealed interface ShoppingContentState {
    data object Loading : ShoppingContentState
    data object Empty : ShoppingContentState
    data class Success(
        val items: List<ShoppingItemUi>,
        val recipes: List<ShoppingRecipeUi>
    ) : ShoppingContentState
}

/**
 * State dialog tambah item manual pada layar S10.
 */
data class AddManualDialogState(
    val isOpen: Boolean = false,
    val name: String = "",
    val measure: String = "",
    @param:StringRes val nameErrorRes: Int? = null,
    @param:StringRes val measureErrorRes: Int? = null,
    val isSubmitting: Boolean = false
)

/**
 * Pesan satu kali tampil untuk snackbar pada layar Daftar Belanja S10.
 */
sealed interface ShoppingUiMessage {
    data class Resource(@param:StringRes val resId: Int) : ShoppingUiMessage
}

/**
 * State lengkap layar Daftar Belanja S10 yang diekspos oleh [ShoppingViewModel].
 */
data class ShoppingUiState(
    val contentState: ShoppingContentState = ShoppingContentState.Loading,
    val isOnline: Boolean = true,
    val isLoggedIn: Boolean = true,
    val addDialog: AddManualDialogState = AddManualDialogState(),
    val pendingShareText: String? = null,
    val message: ShoppingUiMessage? = null
)

internal fun ShoppingItem.toUi(): ShoppingItemUi = ShoppingItemUi(
    id = id,
    displayName = displayName,
    formattedMeasures = ShoppingTextFormatter.formatMeasures(sources),
    isChecked = isChecked
)

internal fun ShoppingRecipeInfo.toUi(): ShoppingRecipeUi = ShoppingRecipeUi(
    id = recipe.id,
    recipeKey = recipe.recipeKey,
    title = title,
    multiplier = recipe.multiplier
)
