package com.resepharian.app.domain.usecase

import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.repository.RecipeRepository
import javax.inject.Inject

/**
 * Use case untuk mengambil daftar area/asal masakan dari TheMealDB.
 */
class GetAreas @Inject constructor(
    private val recipeRepository: RecipeRepository
) {
    suspend operator fun invoke(): AppResult<List<String>> = recipeRepository.getAreas()
}
