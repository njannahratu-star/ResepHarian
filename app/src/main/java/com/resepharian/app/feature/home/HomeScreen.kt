package com.resepharian.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resepharian.app.R
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.model.RecipeSource
import com.resepharian.app.ui.components.OfflineBanner
import com.resepharian.app.ui.theme.ResepHarianTheme

/**
 * Layar Beranda S05 yang terhubung ke [HomeViewModel].
 */
@Composable
fun HomeScreen(
    onNavigateToSearch: (String) -> Unit,
    onNavigateToCategory: (String) -> Unit,
    onNavigateToArea: (String) -> Unit,
    onNavigateToDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState.randomRecipeNavigationKey) {
        val recipeKey = uiState.randomRecipeNavigationKey ?: return@LaunchedEffect
        onNavigateToDetail(recipeKey)
        viewModel.onRandomRecipeNavigated()
    }

    LaunchedEffect(uiState.message) {
        val message = uiState.message ?: return@LaunchedEffect
        val text = when (message) {
            is HomeUiMessage.Error -> formatAppErrorMessage(context, message.error)
        }
        snackbarHostState.showSnackbar(text)
        viewModel.onMessageShown()
    }

    Box(modifier = modifier.fillMaxSize()) {
        HomeContent(
            uiState = uiState,
            onSearchQueryChange = viewModel::onSearchQueryChange,
            onSearchSubmit = {
                val trimmed = uiState.searchQuery.trim()
                if (trimmed.isNotEmpty()) {
                    onNavigateToSearch(trimmed)
                }
            },
            onCategoryClick = onNavigateToCategory,
            onAreaClick = onNavigateToArea,
            onPickRandomRecipe = viewModel::pickRandomRecipe,
            onRandomRecipeCardClick = onNavigateToDetail,
            onRetryCategories = viewModel::retryCategories,
            onRetryAreas = viewModel::retryAreas,
            onRetryRandomRecipe = viewModel::retryRandomRecipe
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/**
 * Tampilan stateless untuk layar Beranda S05.
 */
@Composable
internal fun HomeContent(
    uiState: HomeUiState,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onAreaClick: (String) -> Unit,
    onPickRandomRecipe: () -> Unit,
    onRandomRecipeCardClick: (String) -> Unit,
    onRetryCategories: () -> Unit,
    onRetryAreas: () -> Unit,
    onRetryRandomRecipe: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        OfflineBanner(isOffline = !uiState.isOnline)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                HomeHeaderSection(
                    query = uiState.searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onSearchSubmit = onSearchSubmit
                )
            }
            item {
                RandomRecipeSection(
                    state = uiState.randomRecipeState,
                    onPickRandomRecipe = onPickRandomRecipe,
                    onRecipeClick = onRandomRecipeCardClick,
                    onRetry = onRetryRandomRecipe
                )
            }
            item {
                TagSection(
                    title = stringResource(id = R.string.home_categories_title),
                    emptyMessage = stringResource(id = R.string.home_categories_empty),
                    state = uiState.categoriesState,
                    onItemClick = onCategoryClick,
                    onRetry = onRetryCategories
                )
            }
            item {
                TagSection(
                    title = stringResource(id = R.string.home_areas_title),
                    emptyMessage = stringResource(id = R.string.home_areas_empty),
                    state = uiState.areasState,
                    onItemClick = onAreaClick,
                    onRetry = onRetryAreas
                )
            }
        }
    }
}

@Composable
private fun HomeHeaderSection(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(id = R.string.home_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = {
                Text(text = stringResource(id = R.string.home_search_placeholder))
            },
            trailingIcon = {
                IconButton(
                    onClick = onSearchSubmit,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_home_search),
                        contentDescription = stringResource(id = R.string.home_search_button_description)
                    )
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() })
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeContentPreview() {
    ResepHarianTheme {
        HomeContent(
            uiState = HomeUiState(
                categoriesState = HomeSectionState.Success(listOf("Beef", "Chicken", "Seafood")),
                areasState = HomeSectionState.Success(listOf("Indonesian", "Japanese", "Italian")),
                randomRecipeState = HomeSectionState.Success(
                    Recipe(
                        recipeKey = "api:52772",
                        source = RecipeSource.API,
                        externalId = "52772",
                        title = "Teriyaki Chicken Casserole",
                        originalLang = "en",
                        category = "Chicken",
                        area = "Japanese"
                    )
                ),
                isOnline = false
            ),
            onSearchQueryChange = {},
            onSearchSubmit = {},
            onCategoryClick = {},
            onAreaClick = {},
            onPickRandomRecipe = {},
            onRandomRecipeCardClick = {},
            onRetryCategories = {},
            onRetryAreas = {},
            onRetryRandomRecipe = {}
        )
    }
}
