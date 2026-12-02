package com.resepharian.app.feature.shopping

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resepharian.app.R
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.core.util.ShareTextBuilder
import com.resepharian.app.domain.model.ShoppingItem
import com.resepharian.app.domain.usecase.AddManualShoppingItem
import com.resepharian.app.domain.usecase.DeleteShoppingItem
import com.resepharian.app.domain.usecase.ObserveShoppingList
import com.resepharian.app.domain.usecase.RemoveRecipeFromShopping
import com.resepharian.app.domain.usecase.ToggleShoppingItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * ViewModel layar Daftar Belanja S10 yang bekerja sepenuhnya offline dari Room melalui use case.
 */
@HiltViewModel
class ShoppingViewModel @Inject constructor(
    private val observeShoppingList: ObserveShoppingList,
    private val toggleShoppingItem: ToggleShoppingItem,
    private val deleteShoppingItem: DeleteShoppingItem,
    private val addManualShoppingItem: AddManualShoppingItem,
    private val removeRecipeFromShopping: RemoveRecipeFromShopping,
    private val connectivityObserver: ConnectivityObserver,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShoppingUiState())
    val uiState: StateFlow<ShoppingUiState> = _uiState.asStateFlow()
    private var latestItems: List<ShoppingItem> = emptyList()

    init {
        viewModelScope.launch(dispatcherProvider.main) {
            combine(
                observeShoppingList.observeItems(),
                observeShoppingList.observeRecipes()
            ) { items, recipes ->
                latestItems = items
                if (items.isEmpty() && recipes.isEmpty()) {
                    ShoppingContentState.Empty
                } else {
                    val sortedItems = items
                        .sortedBy { it.isChecked }
                        .map { it.toUi() }
                    ShoppingContentState.Success(
                        items = sortedItems,
                        recipes = recipes.map { it.toUi() }
                    )
                }
            }.collect { nextContent ->
                _uiState.update { it.copy(contentState = nextContent) }
            }
        }
        viewModelScope.launch(dispatcherProvider.main) {
            observeShoppingList.observeIsLoggedIn().collect { loggedIn ->
                _uiState.update { it.copy(isLoggedIn = loggedIn) }
            }
        }
        viewModelScope.launch(dispatcherProvider.main) {
            connectivityObserver.isOnline.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }
    }

    fun onToggleItem(itemId: String, isChecked: Boolean) {
        viewModelScope.launch(dispatcherProvider.main) {
            handleActionResult(toggleShoppingItem(itemId, isChecked))
        }
    }

    fun onDeleteItem(itemId: String) {
        viewModelScope.launch(dispatcherProvider.main) {
            handleActionResult(deleteShoppingItem(itemId))
        }
    }

    fun onRemoveRecipe(shoppingRecipeId: String) {
        viewModelScope.launch(dispatcherProvider.main) {
            handleActionResult(removeRecipeFromShopping(shoppingRecipeId))
        }
    }

    fun onOpenAddDialog() {
        _uiState.update {
            it.copy(addDialog = AddManualDialogState(isOpen = true))
        }
    }

    fun onDismissAddDialog() {
        _uiState.update {
            it.copy(addDialog = AddManualDialogState(isOpen = false))
        }
    }

    fun onManualNameChanged(name: String) {
        _uiState.update { state ->
            state.copy(
                addDialog = state.addDialog.copy(
                    name = name,
                    nameErrorRes = null
                )
            )
        }
    }

    fun onManualMeasureChanged(measure: String) {
        _uiState.update { state ->
            state.copy(
                addDialog = state.addDialog.copy(
                    measure = measure,
                    measureErrorRes = null
                )
            )
        }
    }

    fun onSubmitManualItem() {
        val currentDialog = _uiState.value.addDialog
        if (currentDialog.isSubmitting) return

        val trimmedName = currentDialog.name.trim()
        val trimmedMeasure = currentDialog.measure.trim()
        val nameErrorRes = when {
            trimmedName.isEmpty() -> R.string.shopping_error_name_empty
            trimmedName.length > AddManualShoppingItem.MAX_NAME_LENGTH ->
                R.string.shopping_error_name_too_long
            else -> null
        }
        val measureErrorRes = if (trimmedMeasure.length > AddManualShoppingItem.MAX_MEASURE_LENGTH) {
            R.string.shopping_error_measure_too_long
        } else {
            null
        }

        if (nameErrorRes != null || measureErrorRes != null) {
            _uiState.update { state ->
                state.copy(
                    addDialog = state.addDialog.copy(
                        nameErrorRes = nameErrorRes,
                        measureErrorRes = measureErrorRes
                    )
                )
            }
            return
        }

        _uiState.update { state ->
            state.copy(addDialog = state.addDialog.copy(isSubmitting = true))
        }

        viewModelScope.launch(dispatcherProvider.main) {
            when (val result = addManualShoppingItem(trimmedName, trimmedMeasure)) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        state.copy(addDialog = AddManualDialogState(isOpen = false))
                    }
                }

                is AppResult.Error -> {
                    _uiState.update { state ->
                        state.copy(addDialog = state.addDialog.copy(isSubmitting = false))
                    }
                    handleActionResult(result)
                }
            }
        }
    }

    fun onShareClick(date: LocalDate = LocalDate.now()) {
        val shareText = ShareTextBuilder.build(latestItems, date)
        if (shareText == null) {
            _uiState.update {
                it.copy(message = ShoppingUiMessage.Resource(R.string.shopping_share_empty))
            }
            return
        }
        _uiState.update { it.copy(pendingShareText = shareText) }
    }

    fun onShareHandled() {
        _uiState.update { it.copy(pendingShareText = null) }
    }

    fun onShareUnavailable() {
        _uiState.update {
            it.copy(message = ShoppingUiMessage.Resource(R.string.shopping_share_unavailable))
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    private fun handleActionResult(result: AppResult<Unit>) {
        if (result is AppResult.Error) {
            val resId = when (result.error) {
                is AppError.Auth -> R.string.shopping_login_required
                else -> R.string.shopping_error_action
            }
            _uiState.update { it.copy(message = ShoppingUiMessage.Resource(resId)) }
        }
    }
}
