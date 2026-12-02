package com.resepharian.app.feature.shopping

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resepharian.app.R
import com.resepharian.app.ui.components.EmptyView
import com.resepharian.app.ui.components.LoadingView
import com.resepharian.app.ui.components.OfflineBanner
import com.resepharian.app.ui.theme.ResepHarianTheme

/**
 * Layar Daftar Belanja S10 yang terhubung ke [ShoppingViewModel].
 */
@Composable
fun ShoppingScreen(
    modifier: Modifier = Modifier,
    viewModel: ShoppingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ShoppingContent(
        uiState = uiState,
        onToggleItem = viewModel::onToggleItem,
        onDeleteItem = viewModel::onDeleteItem,
        onRemoveRecipe = viewModel::onRemoveRecipe,
        onOpenAddDialog = viewModel::onOpenAddDialog,
        onDismissAddDialog = viewModel::onDismissAddDialog,
        onManualNameChanged = viewModel::onManualNameChanged,
        onManualMeasureChanged = viewModel::onManualMeasureChanged,
        onSubmitManualItem = viewModel::onSubmitManualItem,
        onShareClick = { viewModel.onShareClick() },
        onShareHandled = viewModel::onShareHandled,
        onShareUnavailable = viewModel::onShareUnavailable,
        onMessageShown = viewModel::onMessageShown,
        modifier = modifier
    )
}

/**
 * Tampilan stateless layar Daftar Belanja S10 yang berfungsi penuh secara offline.
 */
@Composable
internal fun ShoppingContent(
    uiState: ShoppingUiState,
    onToggleItem: (String, Boolean) -> Unit,
    onDeleteItem: (String) -> Unit,
    onRemoveRecipe: (String) -> Unit,
    onOpenAddDialog: () -> Unit,
    onDismissAddDialog: () -> Unit,
    onManualNameChanged: (String) -> Unit,
    onManualMeasureChanged: (String) -> Unit,
    onSubmitManualItem: () -> Unit,
    onShareClick: () -> Unit,
    onShareHandled: () -> Unit,
    onShareUnavailable: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val chooserTitle = stringResource(id = R.string.shopping_share_chooser_title)
    val pendingMessage = (uiState.message as? ShoppingUiMessage.Resource)?.let {
        stringResource(id = it.resId)
    }

    LaunchedEffect(pendingMessage) {
        if (pendingMessage != null) {
            snackbarHostState.showSnackbar(pendingMessage)
            onMessageShown()
        }
    }

    LaunchedEffect(uiState.pendingShareText) {
        val shareText = uiState.pendingShareText ?: return@LaunchedEffect
        onShareHandled()
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        val chooserIntent = Intent.createChooser(sendIntent, chooserTitle)
        try {
            context.startActivity(chooserIntent)
        } catch (_: ActivityNotFoundException) {
            onShareUnavailable()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenAddDialog,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_shopping_add),
                    contentDescription = stringResource(id = R.string.shopping_add_manual_description)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OfflineBanner(isOffline = !uiState.isOnline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.shopping_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onShareClick,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_shopping_share),
                        contentDescription = stringResource(id = R.string.shopping_share_button_description),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (val content = uiState.contentState) {
                    ShoppingContentState.Loading -> LoadingView(modifier = Modifier.fillMaxSize())

                    ShoppingContentState.Empty -> EmptyView(
                        message = stringResource(id = R.string.shopping_empty_title),
                        subtitle = stringResource(
                            id = if (uiState.isLoggedIn) {
                                R.string.shopping_empty_subtitle
                            } else {
                                R.string.shopping_login_required
                            }
                        ),
                        modifier = Modifier.fillMaxSize()
                    )

                    is ShoppingContentState.Success -> ShoppingSuccessList(
                        content = content,
                        onToggleItem = onToggleItem,
                        onDeleteItem = onDeleteItem,
                        onRemoveRecipe = onRemoveRecipe
                    )
                }
            }
        }
    }

    if (uiState.addDialog.isOpen) {
        AddManualItemDialog(
            dialogState = uiState.addDialog,
            onNameChanged = onManualNameChanged,
            onMeasureChanged = onManualMeasureChanged,
            onDismiss = onDismissAddDialog,
            onConfirm = onSubmitManualItem
        )
    }
}

@Composable
private fun ShoppingSuccessList(
    content: ShoppingContentState.Success,
    onToggleItem: (String, Boolean) -> Unit,
    onDeleteItem: (String) -> Unit,
    onRemoveRecipe: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (content.items.isNotEmpty()) {
            item(key = "section_items") {
                Text(
                    text = stringResource(id = R.string.shopping_items_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
            items(
                items = content.items,
                key = { "item_${it.id}" }
            ) { item ->
                ShoppingItemRow(
                    item = item,
                    onToggle = { checked -> onToggleItem(item.id, checked) },
                    onDelete = { onDeleteItem(item.id) }
                )
            }
        }

        if (content.recipes.isNotEmpty()) {
            item(key = "section_recipes") {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.shopping_recipes_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
            items(
                items = content.recipes,
                key = { "recipe_${it.id}" }
            ) { recipe ->
                ShoppingRecipeRow(
                    recipe = recipe,
                    onRemove = { onRemoveRecipe(recipe.id) }
                )
            }
        }
    }
}

@Composable
private fun ShoppingItemRow(
    item: ShoppingItemUi,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.isChecked,
                onCheckedChange = onToggle,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (item.isChecked) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textDecoration = if (item.isChecked) {
                        TextDecoration.LineThrough
                    } else {
                        TextDecoration.None
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.formattedMeasures,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_shopping_delete),
                    contentDescription = stringResource(
                        id = R.string.shopping_delete_item_description,
                        item.displayName
                    ),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun ShoppingRecipeRow(
    recipe: ShoppingRecipeUi,
    onRemove: () -> Unit
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = recipe.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (recipe.multiplier != 1.0) {
                    Text(
                        text = stringResource(
                            id = R.string.shopping_recipe_multiplier,
                            formatMultiplier(recipe.multiplier)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_shopping_delete),
                    contentDescription = stringResource(
                        id = R.string.shopping_remove_recipe_description,
                        recipe.title
                    ),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun AddManualItemDialog(
    dialogState: AddManualDialogState,
    onNameChanged: (String) -> Unit,
    onMeasureChanged: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(id = R.string.shopping_add_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = dialogState.name,
                    onValueChange = onNameChanged,
                    label = { Text(text = stringResource(id = R.string.shopping_add_name_label)) },
                    placeholder = {
                        Text(text = stringResource(id = R.string.shopping_add_name_placeholder))
                    },
                    isError = dialogState.nameErrorRes != null,
                    supportingText = dialogState.nameErrorRes?.let { resId ->
                        { Text(text = stringResource(id = resId)) }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dialogState.measure,
                    onValueChange = onMeasureChanged,
                    label = {
                        Text(text = stringResource(id = R.string.shopping_add_measure_label))
                    },
                    placeholder = {
                        Text(text = stringResource(id = R.string.shopping_add_measure_placeholder))
                    },
                    isError = dialogState.measureErrorRes != null,
                    supportingText = dialogState.measureErrorRes?.let { resId ->
                        { Text(text = stringResource(id = resId)) }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !dialogState.isSubmitting,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(text = stringResource(id = R.string.shopping_add_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !dialogState.isSubmitting,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(text = stringResource(id = R.string.shopping_add_cancel))
            }
        }
    )
}

private fun formatMultiplier(multiplier: Double): String =
    if (multiplier % 1.0 == 0.0) multiplier.toInt().toString() else multiplier.toString()

@Preview(showBackground = true)
@Composable
private fun ShoppingContentPreview() {
    ResepHarianTheme {
        ShoppingContent(
            uiState = ShoppingUiState(
                contentState = ShoppingContentState.Success(
                    items = listOf(
                        ShoppingItemUi("1", "Bawang putih", "2 siung + 1 sdt", false),
                        ShoppingItemUi("2", "Garam", "1 sdt", true)
                    ),
                    recipes = listOf(
                        ShoppingRecipeUi("sr1", "api:52772", "Teriyaki Chicken", 1.0)
                    )
                ),
                isOnline = false
            ),
            onToggleItem = { _, _ -> },
            onDeleteItem = {},
            onRemoveRecipe = {},
            onOpenAddDialog = {},
            onDismissAddDialog = {},
            onManualNameChanged = {},
            onManualMeasureChanged = {},
            onSubmitManualItem = {},
            onShareClick = {},
            onShareHandled = {},
            onShareUnavailable = {},
            onMessageShown = {}
        )
    }
}
