package com.resepharian.app.domain.usecase

import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.QueryTranslator
import com.resepharian.app.domain.model.RecipeSummary
import com.resepharian.app.domain.repository.RecipeRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Use case pencarian resep yang men-trim kata kunci, memvalidasi panjang minimal 2 karakter (BR-06),
 * menerjemahkan kueri lewat [QueryTranslator] (BR-07), dan menyediakan fallback pencarian lokal Room.
 */
class SearchRecipes @Inject constructor(
    private val recipeRepository: RecipeRepository,
    private val queryTranslator: QueryTranslator
) {

    suspend operator fun invoke(query: String): AppResult<List<RecipeSummary>> {
        val trimmed = query.trim()
        if (trimmed.length < MIN_QUERY_LENGTH) {
            return AppResult.Success(emptyList())
        }

        val translated = queryTranslator.translateToEnglish(trimmed).trim().ifEmpty { trimmed }
        return recipeRepository.searchMeals(translated)
    }

    fun observeLocal(query: String, uid: String = ""): Flow<List<RecipeSummary>> =
        recipeRepository.observeLocalSearch(query.trim(), uid)

    companion object {
        const val MIN_QUERY_LENGTH = 2
    }
}
