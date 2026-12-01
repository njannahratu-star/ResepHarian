package com.resepharian.app.feature.favorite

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
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        OfflineBanner(isOffline = !uiState.isOnline)
        Text(
            text = stringResource(id = R.string.favorite_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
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
                            FavoriteRecipeCard(
                                recipe = recipe,
                                onClick = { onRecipeClick(recipe.recipeKey) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteRecipeCard(
    recipe: Recipe,
    onClick: () -> Unit
) {
    val displayTitle = recipe.titleId?.takeIf { it.isNotBlank() } ?: recipe.title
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
                isOnline = false
            ),
            onRecipeClick = {}
        )
    }
}
