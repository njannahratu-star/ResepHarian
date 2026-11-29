package com.resepharian.app.domain.usecase

import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.repository.RecipeRepository
import javax.inject.Inject

/**
 * Use case untuk mengambil satu resep acak dari TheMealDB.
 */
class GetRandomRecipe @Inject constructor(
    private val recipeRepository: RecipeRepository
) {
    suspend operator fun invoke(): AppResult<Recipe> = recipeRepository.getRandomMeal()
}
