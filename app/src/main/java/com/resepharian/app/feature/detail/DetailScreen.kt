package com.resepharian.app.feature.detail

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.resepharian.app.R
import com.resepharian.app.core.common.AppError
import com.resepharian.app.ui.components.ErrorView
import com.resepharian.app.ui.components.LoadingView
import com.resepharian.app.ui.components.OfflineBanner
import com.resepharian.app.ui.theme.ResepHarianTheme

/**
 * Layar Detail Resep S07 versi dasar yang terhubung ke [DetailViewModel].
 */
@Composable
fun DetailScreen(
    recipeKey: String,
    modifier: Modifier = Modifier,
    onNavigateToShopping: () -> Unit = {},
    viewModel: DetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(recipeKey) {
        viewModel.ensureLoaded(recipeKey)
    }

    LaunchedEffect(uiState.message) {
        val current = uiState.message ?: return@LaunchedEffect
        val (text, showAction) = when (current) {
            is DetailUiMessage.Resource ->
                context.getString(current.resId) to current.showGoToShoppingAction
        }
        val actionLabel = if (showAction) {
            context.getString(R.string.detail_add_shopping_action)
        } else {
            null
        }
        val snackbarResult = snackbarHostState.showSnackbar(
            message = text,
            actionLabel = actionLabel,
            duration = SnackbarDuration.Short
        )
        viewModel.onMessageShown()
        if (snackbarResult == SnackbarResult.ActionPerformed) {
            onNavigateToShopping()
        }
    }

    DetailContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onRetry = viewModel::retry,
        onToggleFavorite = viewModel::onToggleFavoriteClick,
        onAddToShopping = viewModel::onAddToShoppingClick,
        onWatchVideoClick = { url ->
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            try {
                context.startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(
                    context,
                    context.getString(R.string.detail_video_unavailable_message),
                    Toast.LENGTH_SHORT
                ).show()
            }
        },
        modifier = modifier
    )
}

/**
 * Tampilan stateless untuk layar Detail Resep S07.
 */
@Composable
internal fun DetailContent(
    uiState: DetailUiState,
    snackbarHostState: SnackbarHostState,
    onRetry: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToShopping: () -> Unit,
    onWatchVideoClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            OfflineBanner(isOffline = !uiState.isOnline)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (val content = uiState.contentState) {
                    DetailContentState.Loading -> LoadingView(modifier = Modifier.fillMaxSize())

                    is DetailContentState.Error -> ErrorView(
                        message = resolveDetailError(content.error),
                        onRetry = onRetry,
                        modifier = Modifier.fillMaxSize()
                    )

                    is DetailContentState.Success -> DetailRecipeBody(
                        recipe = content.recipe,
                        isFavorite = uiState.isFavorite,
                        isFavoriteEnabled = uiState.isFavoriteEnabled,
                        isAddingToShopping = uiState.isAddingToShopping,
                        onToggleFavorite = onToggleFavorite,
                        onAddToShopping = onAddToShopping,
                        onWatchVideoClick = onWatchVideoClick
                    )
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun DetailRecipeBody(
    recipe: DetailRecipeUi,
    isFavorite: Boolean,
    isFavoriteEnabled: Boolean,
    isAddingToShopping: Boolean,
    onToggleFavorite: () -> Unit,
    onAddToShopping: () -> Unit,
    onWatchVideoClick: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AsyncImage(
                model = recipe.thumbUrl,
                contentDescription = stringResource(
                    id = R.string.detail_image_description,
                    recipe.title
                ),
                placeholder = painterResource(id = R.drawable.ic_status_empty),
                error = painterResource(id = R.drawable.ic_status_empty),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(MaterialTheme.shapes.large)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = recipe.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onToggleFavorite,
                    enabled = isFavoriteEnabled,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_nav_favorite),
                        contentDescription = stringResource(
                            id = if (isFavorite) {
                                R.string.favorite_remove_description
                            } else {
                                R.string.favorite_add_description
                            }
                        ),
                        tint = if (isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        }
                    )
                }
            }
            if (!isFavoriteEnabled) {
                Text(
                    text = stringResource(id = R.string.favorite_login_required),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val metadata = listOfNotNull(recipe.category, recipe.area).joinToString(" • ")
            if (metadata.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = metadata,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Button(
                onClick = onAddToShopping,
                enabled = !isAddingToShopping,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(
                    text = stringResource(
                        id = if (isAddingToShopping) {
                            R.string.detail_add_to_shopping_adding
                        } else {
                            R.string.detail_add_to_shopping_button
                        }
                    ),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        val videoUrl = recipe.youtubeUrl
        if (!videoUrl.isNullOrBlank()) {
            item {
                OutlinedButton(
                    onClick = { onWatchVideoClick(videoUrl) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.detail_watch_video),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        item {
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(id = R.string.detail_ingredients_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (recipe.ingredients.isEmpty()) {
            item {
                Text(
                    text = stringResource(id = R.string.detail_ingredients_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            itemsIndexed(recipe.ingredients) { _, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = item.measure,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(id = R.string.detail_steps_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (recipe.steps.isEmpty()) {
            item {
                Text(
                    text = stringResource(id = R.string.detail_steps_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            itemsIndexed(recipe.steps) { index, step ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.detail_step_number, index + 1),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (recipe.showTheMealDbCredit) {
            item {
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.detail_credit_themealdb),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun resolveDetailError(error: AppError): String = when (error) {
    AppError.Network -> stringResource(id = R.string.detail_error_network)
    AppError.Timeout -> stringResource(id = R.string.detail_error_timeout)
    is AppError.Server -> stringResource(id = R.string.detail_error_server, error.code)
    AppError.NotFound -> stringResource(id = R.string.detail_error_not_found)
    is AppError.Validation -> error.message.ifBlank {
        stringResource(id = R.string.detail_error_unknown)
    }
    is AppError.Auth, is AppError.Unknown -> stringResource(id = R.string.detail_error_unknown)
}

@Preview(showBackground = true)
@Composable
private fun DetailContentPreview() {
    ResepHarianTheme {
        DetailContent(
            uiState = DetailUiState(
                contentState = DetailContentState.Success(
                    DetailRecipeUi(
                        recipeKey = "api:52772",
                        title = "Teriyaki Chicken Casserole",
                        thumbUrl = null,
                        category = "Chicken",
                        area = "Japanese",
                        ingredients = listOf(
                            DetailIngredientItem("Chicken", "500 g"),
                            DetailIngredientItem("Salt", "")
                        ),
                        steps = listOf("Preheat oven to 180C.", "Bake until tender."),
                        youtubeUrl = "https://www.youtube.com/watch?v=example",
                        showTheMealDbCredit = true
                    )
                ),
                isFavorite = true,
                isFavoriteEnabled = true,
                isOnline = false
            ),
            snackbarHostState = SnackbarHostState(),
            onRetry = {},
            onToggleFavorite = {},
            onAddToShopping = {},
            onWatchVideoClick = {}
        )
    }
}
