package com.resepharian.app.data.remote.mealdb

import com.resepharian.app.core.util.NameNormalizer
import com.resepharian.app.data.local.entity.RecipeEntity
import com.resepharian.app.data.local.entity.RecipeIngredientEntity
import com.resepharian.app.data.remote.mealdb.dto.MealDto
import com.resepharian.app.data.remote.mealdb.dto.MealFilterResponse
import com.resepharian.app.data.remote.mealdb.dto.MealSummaryDto
import com.resepharian.app.data.remote.mealdb.dto.RecipeSummary

/**
 * Hasil pemetaan satu [MealDto] menjadi [RecipeEntity] beserta daftar [RecipeIngredientEntity]-nya.
 */
data class MappedMeal(
    val recipe: RecipeEntity,
    val ingredients: List<RecipeIngredientEntity>
)

/**
 * Mapper murni untuk mengubah DTO TheMealDB menjadi entity Room dan ringkasan resep.
 */
object MealMapper {

    private const val SOURCE_API = "API"
    private const val ORIGINAL_LANG_EN = "en"

    /**
     * Memetakan [dto] penuh dari TheMealDB ke [MappedMeal] dengan waktu ambil [fetchedAt].
     */
    fun toRecipeWithIngredients(dto: MealDto, fetchedAt: Long): MappedMeal {
        val cleanId = dto.idMeal.trim()
        val recipeKey = "api:$cleanId"

        val recipe = RecipeEntity(
            recipeKey = recipeKey,
            source = SOURCE_API,
            externalId = cleanId,
            ownerUid = null,
            title = dto.strMeal.trim(),
            originalLang = ORIGINAL_LANG_EN,
            titleId = null,
            category = dto.strCategory.nullIfBlank(),
            area = dto.strArea.nullIfBlank(),
            tags = dto.strTags.nullIfBlank(),
            instructions = dto.strInstructions
                ?.replace("\r\n", "\n")
                ?.trim()
                .orEmpty(),
            instructionsId = null,
            thumbUrl = dto.strMealThumb.nullIfBlank(),
            youtubeUrl = dto.strYoutube.nullIfBlank(),
            sourceUrl = dto.strSource.nullIfBlank(),
            fetchedAt = fetchedAt,
            uid = null,
            updatedAt = fetchedAt,
            isDeleted = 0,
            syncState = 0
        )

        val ingredients = buildList {
            var nextPosition = 1
            for ((rawName, rawMeasure) in ingredientPairs(dto)) {
                val trimmedName = rawName?.trim().orEmpty()
                if (trimmedName.isEmpty()) continue

                val nameKey = NameNormalizer.normalize(trimmedName)
                if (nameKey.isEmpty()) continue

                add(
                    RecipeIngredientEntity(
                        recipeKey = recipeKey,
                        position = nextPosition++,
                        name = trimmedName,
                        nameKey = nameKey,
                        nameId = null,
                        measure = rawMeasure?.trim().orEmpty(),
                        measureId = null
                    )
                )
            }
        }

        return MappedMeal(recipe = recipe, ingredients = ingredients)
    }

    /**
     * Memetakan satu [dto] ringkas dari `filter.php` menjadi [RecipeSummary].
     */
    fun toSummary(dto: MealSummaryDto): RecipeSummary {
        val cleanId = dto.idMeal.trim()
        return RecipeSummary(
            recipeKey = "api:$cleanId",
            externalId = cleanId,
            title = dto.strMeal.trim(),
            thumbUrl = dto.strMealThumb.nullIfBlank()
        )
    }

    /**
     * Memetakan seluruh daftar pada [response] `filter.php` menjadi daftar [RecipeSummary].
     */
    fun toSummaryList(response: MealFilterResponse): List<RecipeSummary> =
        response.meals.orEmpty().map(::toSummary)

    private fun ingredientPairs(dto: MealDto): List<Pair<String?, String?>> = listOf(
        dto.strIngredient1 to dto.strMeasure1,
        dto.strIngredient2 to dto.strMeasure2,
        dto.strIngredient3 to dto.strMeasure3,
        dto.strIngredient4 to dto.strMeasure4,
        dto.strIngredient5 to dto.strMeasure5,
        dto.strIngredient6 to dto.strMeasure6,
        dto.strIngredient7 to dto.strMeasure7,
        dto.strIngredient8 to dto.strMeasure8,
        dto.strIngredient9 to dto.strMeasure9,
        dto.strIngredient10 to dto.strMeasure10,
        dto.strIngredient11 to dto.strMeasure11,
        dto.strIngredient12 to dto.strMeasure12,
        dto.strIngredient13 to dto.strMeasure13,
        dto.strIngredient14 to dto.strMeasure14,
        dto.strIngredient15 to dto.strMeasure15,
        dto.strIngredient16 to dto.strMeasure16,
        dto.strIngredient17 to dto.strMeasure17,
        dto.strIngredient18 to dto.strMeasure18,
        dto.strIngredient19 to dto.strMeasure19,
        dto.strIngredient20 to dto.strMeasure20
    )

    private fun String?.nullIfBlank(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
}
