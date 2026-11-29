package com.resepharian.app.domain.usecase

import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.model.RecipeSummary
import com.resepharian.app.domain.repository.RecipeRepository
import javax.inject.Inject

/**
 * Use case untuk memfilter daftar ringkasan resep berdasarkan kategori.
 */
class FilterByCategory @Inject constructor(
    private val recipeRepository: RecipeRepository
) {
    suspend operator fun invoke(category: String): AppResult<List<RecipeSummary>> =
        recipeRepository.filterByCategory(category)
}
