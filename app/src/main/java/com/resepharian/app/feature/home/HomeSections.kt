package com.resepharian.app.feature.home

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.resepharian.app.R
import com.resepharian.app.core.common.AppError
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.ui.components.EmptyView
import com.resepharian.app.ui.components.ErrorView
import com.resepharian.app.ui.components.LoadingView

/**
 * Bagian Resep Acak pada layar Beranda beserta tombol pembuka detail acak.
 */
@Composable
internal fun RandomRecipeSection(
    state: HomeSectionState<Recipe>,
    onPickRandomRecipe: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(id = R.string.home_random_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Button(
                onClick = onPickRandomRecipe,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_home_random),
                    contentDescription = stringResource(id = R.string.home_random_icon_description),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(id = R.string.home_random_button),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
        SectionStateContainer(
            state = state,
            emptyMessage = stringResource(id = R.string.home_random_empty),
            onRetry = onRetry
        ) { recipe ->
            RandomRecipeCard(
                recipe = recipe,
                onClick = { onRecipeClick(recipe.recipeKey) }
            )
        }
    }
}

@Composable
private fun RandomRecipeCard(
    recipe: Recipe,
    onClick: () -> Unit
) {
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
            if (!recipe.thumbUrl.isNullOrBlank()) {
                AsyncImage(
                    model = recipe.thumbUrl,
                    contentDescription = recipe.titleId ?: recipe.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = recipe.titleId ?: recipe.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val metadata = listOfNotNull(recipe.category, recipe.area).joinToString(" • ")
                if (metadata.isNotEmpty()) {
                    Text(
                        text = metadata,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = stringResource(id = R.string.home_random_open_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

/**
 * Bagian daftar chip kategori atau area pada layar Beranda.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TagSection(
    title: String,
    emptyMessage: String,
    state: HomeSectionState<List<String>>,
    onItemClick: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        SectionStateContainer(
            state = state,
            emptyMessage = emptyMessage,
            onRetry = onRetry
        ) { items ->
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.forEach { label ->
                    AssistChip(
                        onClick = { onItemClick(label) },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> SectionStateContainer(
    state: HomeSectionState<T>,
    emptyMessage: String,
    onRetry: () -> Unit,
    content: @Composable (T) -> Unit
) {
    when (state) {
        HomeSectionState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            ) {
                LoadingView(modifier = Modifier.fillMaxSize())
            }
        }

        HomeSectionState.Empty -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                EmptyView(
                    message = emptyMessage,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        is HomeSectionState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                ErrorView(
                    message = formatAppErrorMessage(LocalContext.current, state.error),
                    onRetry = onRetry,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        is HomeSectionState.Success -> content(state.data)
    }
}

/**
 * Mengonversi [AppError] menjadi pesan ramah pengguna dari `strings.xml`.
 */
internal fun formatAppErrorMessage(context: Context, error: AppError): String =
    when (error) {
        AppError.Network -> context.getString(R.string.home_error_network)
        AppError.Timeout -> context.getString(R.string.home_error_timeout)
        is AppError.Server -> context.getString(R.string.home_error_server, error.code)
        AppError.NotFound -> context.getString(R.string.home_error_not_found)
        is AppError.Validation -> error.message.ifBlank { context.getString(R.string.home_error_unknown) }
        is AppError.Auth, is AppError.Unknown -> context.getString(R.string.home_error_unknown)
    }
