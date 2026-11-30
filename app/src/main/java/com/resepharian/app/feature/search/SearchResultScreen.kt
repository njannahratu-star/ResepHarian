package com.resepharian.app.feature.search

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.resepharian.app.R
import com.resepharian.app.core.common.AppError
import com.resepharian.app.domain.model.RecipeSummary
import com.resepharian.app.ui.components.EmptyView
import com.resepharian.app.ui.components.ErrorView
import com.resepharian.app.ui.components.LoadingView
import com.resepharian.app.ui.components.OfflineBanner
import com.resepharian.app.ui.theme.ResepHarianTheme

/**
 * Layar Daftar Resep S06 yang terhubung ke [SearchResultViewModel].
 */
@Composable
fun SearchResultScreen(
    onRecipeClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchResultViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SearchResultContent(
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onSearchSubmit = viewModel::onSearchSubmit,
        onRecipeClick = onRecipeClick,
        onRetry = viewModel::retry,
        modifier = modifier
    )
}

/**
 * Tampilan stateless untuk layar Daftar Resep S06.
 */
@Composable
internal fun SearchResultContent(
    uiState: SearchResultUiState,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        OfflineBanner(isOffline = !uiState.isOnline)
        SearchResultHeader(
            uiState = uiState,
            onQueryChange = onQueryChange,
            onSearchSubmit = onSearchSubmit
        )
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (val content = uiState.contentState) {
                SearchResultContentState.Loading -> LoadingView(modifier = Modifier.fillMaxSize())

                SearchResultContentState.Empty -> EmptyView(
                    message = stringResource(id = R.string.search_result_empty),
                    subtitle = stringResource(id = R.string.search_result_empty_subtitle),
                    modifier = Modifier.fillMaxSize()
                )

                is SearchResultContentState.Error -> ErrorView(
                    message = resolveSearchResultError(content.error),
                    onRetry = onRetry,
                    modifier = Modifier.fillMaxSize()
                )

                is SearchResultContentState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = content.recipes,
                            key = { it.recipeKey }
                        ) { recipe ->
                            RecipeSummaryCard(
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
private fun SearchResultHeader(
    uiState: SearchResultUiState,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = resolveHeaderTitle(uiState),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        OutlinedTextField(
            value = uiState.query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = {
                Text(text = stringResource(id = R.string.search_result_search_placeholder))
            },
            trailingIcon = {
                IconButton(
                    onClick = onSearchSubmit,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_home_search),
                        contentDescription = stringResource(
                            id = R.string.search_result_search_button_description
                        )
                    )
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() })
        )
    }
}

@Composable
private fun RecipeSummaryCard(
    recipe: RecipeSummary,
    onClick: () -> Unit
) {
    val displayTitle = recipe.titleId ?: recipe.title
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
                    id = R.string.search_result_recipe_image_description,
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

@Composable
private fun resolveHeaderTitle(uiState: SearchResultUiState): String {
    val label = uiState.filterLabel
    if (label.isBlank()) {
        return stringResource(id = R.string.search_result_title)
    }
    return when (uiState.mode) {
        SearchResultMode.QUERY -> stringResource(id = R.string.search_result_query_title, label)
        SearchResultMode.CATEGORY -> stringResource(id = R.string.search_result_category_title, label)
        SearchResultMode.AREA -> stringResource(id = R.string.search_result_area_title, label)
    }
}

@Composable
private fun resolveSearchResultError(error: AppError): String = when (error) {
    AppError.Network -> stringResource(id = R.string.search_result_error_network)
    AppError.Timeout -> stringResource(id = R.string.search_result_error_timeout)
    is AppError.Server -> stringResource(id = R.string.search_result_error_server, error.code)
    AppError.NotFound -> stringResource(id = R.string.search_result_error_not_found)
    is AppError.Validation -> error.message.ifBlank {
        stringResource(id = R.string.search_result_error_unknown)
    }
    is AppError.Auth, is AppError.Unknown -> stringResource(
        id = R.string.search_result_error_unknown
    )
}

@Preview(showBackground = true)
@Composable
private fun SearchResultContentPreview() {
    ResepHarianTheme {
        SearchResultContent(
            uiState = SearchResultUiState(
                mode = SearchResultMode.QUERY,
                query = "ayam",
                filterLabel = "ayam",
                contentState = SearchResultContentState.Success(
                    listOf(
                        RecipeSummary(
                            recipeKey = "api:1",
                            externalId = "1",
                            title = "Chicken Handi",
                            category = "Chicken",
                            area = "Indian"
                        )
                    )
                ),
                isOnline = false
            ),
            onQueryChange = {},
            onSearchSubmit = {},
            onRecipeClick = {},
            onRetry = {}
        )
    }
}
