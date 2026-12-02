package com.resepharian.app.feature.favorite

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.resepharian.app.R
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.model.RecipeSource
import com.resepharian.app.ui.components.EmptyView
import com.resepharian.app.ui.components.LoadingView
import com.resepharian.app.ui.components.OfflineBanner
import com.resepharian.app.ui.theme.ResepHarianTheme

/**
 * Layar Favorit S09 yang terhubung ke [FavoriteViewModel].
 */
@Composable
fun FavoriteScreen(
    onRecipeClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavoriteViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    FavoriteContent(
        uiState = uiState,
        onRecipeClick = onRecipeClick,
        onEnterSelectionMode = { viewModel.onEnterSelectionMode() },
        onExitSelectionMode = viewModel::onExitSelectionMode,
        onToggleSelectRecipe = viewModel::onToggleSelectRecipe,
        onAddSelectedToShopping = viewModel::onAddSelectedToShopping,
        onMessageShown = viewModel::onMessageShown,
        modifier = modifier
    )
}

/**
 * Tampilan stateless untuk layar Favorit S09 yang tetap bekerja saat offline.
 */
@Composable
internal fun FavoriteContent(
    uiState: FavoriteUiState,
    onRecipeClick: (String) -> Unit,
    onEnterSelectionMode: () -> Unit,
    onExitSelectionMode: () -> Unit,
    onToggleSelectRecipe: (String) -> Unit,
    onAddSelectedToShopping: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState.message) {
        val message = uiState.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(resolveFavoriteMessage(context, message))
        onMessageShown()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (uiState.isSelectionMode) {
                Surface(tonalElevation = 3.dp) {
                    Button(
                        onClick = onAddSelectedToShopping,
                        enabled = uiState.selectedRecipeKeys.isNotEmpty() && !uiState.isAddingSelected,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Text(
                            text = stringResource(
                                id = R.string.favorite_select_add_to_shopping,
                                uiState.selectedRecipeKeys.size
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OfflineBanner(isOffline = !uiState.isOnline)
            FavoriteHeader(
                uiState = uiState,
                onEnterSelectionMode = onEnterSelectionMode,
                onExitSelectionMode = onExitSelectionMode
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (val content = uiState.contentState) {
                    FavoriteContentState.Loading -> LoadingView(modifier = Modifier.fillMaxSize())

                    FavoriteContentState.Empty -> EmptyView(
                        message = stringResource(id = R.string.favorite_empty_title),
                        subtitle = stringResource(
                            id = if (uiState.isLoggedIn) {
                                R.string.favorite_empty_subtitle
                            } else {
                                R.string.favorite_login_required
                            }
                        ),
                        modifier = Modifier.fillMaxSize()
                    )

                    is FavoriteContentState.Success -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = content.recipes,
                                key = { it.recipeKey }
                            ) { recipe ->
                                val isSelected = recipe.recipeKey in uiState.selectedRecipeKeys
                                FavoriteRecipeCard(
                                    recipe = recipe,
                                    isSelectionMode = uiState.isSelectionMode,
                                    isSelected = isSelected,
                                    onClick = {
                                        if (uiState.isSelectionMode) {
                                            onToggleSelectRecipe(recipe.recipeKey)
                                        } else {
                                            onRecipeClick(recipe.recipeKey)
                                        }
                                    },
                                    onToggleSelect = { onToggleSelectRecipe(recipe.recipeKey) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteHeader(
    uiState: FavoriteUiState,
    onEnterSelectionMode: () -> Unit,
    onExitSelectionMode: () -> Unit
) {
    val hasRecipes = (uiState.contentState as? FavoriteContentState.Success)?.recipes?.isNotEmpty() == true
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (uiState.isSelectionMode) {
                stringResource(id = R.string.favorite_select_count, uiState.selectedRecipeKeys.size)
            } else {
                stringResource(id = R.string.favorite_title)
            },
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        if (hasRecipes) {
            if (uiState.isSelectionMode) {
                TextButton(
                    onClick = onExitSelectionMode,
                    enabled = !uiState.isAddingSelected,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text(text = stringResource(id = R.string.favorite_select_cancel_button))
                }
            } else {
                TextButton(
                    onClick = onEnterSelectionMode,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text(text = stringResource(id = R.string.favorite_select_mode_button))
                }
            }
        }
    }
}

@Composable
private fun FavoriteRecipeCard(
    recipe: Recipe,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onToggleSelect: () -> Unit
) {
    val displayTitle = recipe.titleId?.takeIf { it.isNotBlank() } ?: recipe.title
    val selectDescription = stringResource(
        id = R.string.favorite_select_checkbox_description,
        displayTitle
    )
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelect() },
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .semantics { contentDescription = selectDescription }
                )
            }
            AsyncImage(
                model = recipe.thumbUrl,
                contentDescription = stringResource(
                    id = R.string.favorite_recipe_image_description,
                    displayTitle
                ),
                placeholder = painterResource(id = R.drawable.ic_status_empty),
                error = painterResource(id = R.drawable.ic_status_empty),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(MaterialTheme.shapes.medium)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val metadata = listOfNotNull(recipe.category, recipe.area)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                if (metadata.isNotEmpty()) {
                    Text(
                        text = metadata,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun resolveFavoriteMessage(context: Context, message: FavoriteUiMessage): String =
    when (message) {
        is FavoriteUiMessage.Resource -> context.getString(message.resId)
        is FavoriteUiMessage.BatchAddSummary -> when {
            message.failedCount > 0 -> context.getString(
                R.string.favorite_select_summary_with_failed,
                message.addedCount,
                message.alreadyAddedCount,
                message.failedCount
            )

            message.addedCount > 0 && message.alreadyAddedCount > 0 -> context.getString(
                R.string.favorite_select_summary_mixed,
                message.addedCount,
                message.alreadyAddedCount
            )

            message.addedCount > 0 -> context.getString(
                R.string.favorite_select_summary_added,
                message.addedCount
            )

            else -> context.getString(
                R.string.favorite_select_summary_already_added,
                message.alreadyAddedCount
            )
        }
    }

@Preview(showBackground = true)
@Composable
private fun FavoriteContentPreview() {
    ResepHarianTheme {
        FavoriteContent(
            uiState = FavoriteUiState(
                contentState = FavoriteContentState.Success(
                    listOf(
                        Recipe(
                            recipeKey = "api:52772",
                            source = RecipeSource.API,
                            externalId = "52772",
                            title = "Teriyaki Chicken Casserole",
                            originalLang = "en",
                            category = "Chicken",
                            area = "Japanese"
                        )
                    )
                ),
                isSelectionMode = true,
                selectedRecipeKeys = setOf("api:52772"),
                isOnline = false
            ),
            onRecipeClick = {},
            onEnterSelectionMode = {},
            onExitSelectionMode = {},
            onToggleSelectRecipe = {},
            onAddSelectedToShopping = {},
            onMessageShown = {}
        )
    }
}
