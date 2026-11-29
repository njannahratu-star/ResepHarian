package com.resepharian.app.data.local.mapper

import com.resepharian.app.data.local.dao.RecipeWithIngredients
import com.resepharian.app.data.local.entity.RecipeEntity
import com.resepharian.app.data.local.entity.RecipeIngredientEntity
import com.resepharian.app.domain.model.Ingredient
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.model.RecipeSource
import com.resepharian.app.domain.model.RecipeSummary

/**
 * Mengubah [RecipeEntity] beserta [ingredients]-nya menjadi model domain [Recipe].
 */
fun RecipeEntity.toDomain(
    ingredients: List<RecipeIngredientEntity> = emptyList()
): Recipe = Recipe(
    recipeKey = recipeKey,
    source = when (source) {
        RecipeSource.USER.name -> RecipeSource.USER
        else -> RecipeSource.API
    },
    externalId = externalId,
    ownerUid = ownerUid,
    title = title,
    originalLang = originalLang,
    titleId = titleId,
    category = category,
    area = area,
    tags = tags.toTagList(),
    instructions = instructions.toLineList(),
    instructionsId = instructionsId.toLineList(),
    thumbUrl = thumbUrl,
    youtubeUrl = youtubeUrl,
    sourceUrl = sourceUrl,
    fetchedAt = fetchedAt,
    updatedAt = updatedAt,
    ingredients = ingredients
        .sortedBy { it.position }
        .map { it.toDomain() }
)

/**
 * Mengubah relasi [RecipeWithIngredients] menjadi model domain [Recipe].
 */
fun RecipeWithIngredients.toDomain(): Recipe = recipe.toDomain(ingredients)

/**
 * Mengubah [RecipeEntity] menjadi ringkasan [RecipeSummary].
 */
fun RecipeEntity.toSummary(): RecipeSummary = RecipeSummary(
    recipeKey = recipeKey,
    externalId = externalId,
    title = title,
    titleId = titleId,
    thumbUrl = thumbUrl,
    category = category,
    area = area
)

/**
 * Mengubah model domain [Recipe] menjadi [RecipeEntity] untuk penyimpanan Room.
 */
fun Recipe.toEntity(
    uid: String? = ownerUid,
    isDeleted: Int = 0,
    syncState: Int = 0
): RecipeEntity = RecipeEntity(
    recipeKey = recipeKey,
    source = source.name,
    externalId = externalId,
    ownerUid = ownerUid,
    title = title,
    originalLang = originalLang,
    titleId = titleId,
    category = category,
    area = area,
    tags = tags.takeIf { it.isNotEmpty() }?.joinToString(","),
    instructions = instructions.joinToString("\n"),
    instructionsId = instructionsId.takeIf { it.isNotEmpty() }?.joinToString("\n"),
    thumbUrl = thumbUrl,
    youtubeUrl = youtubeUrl,
    sourceUrl = sourceUrl,
    fetchedAt = fetchedAt,
    uid = uid,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
    syncState = syncState
)

/**
 * Mengubah [RecipeIngredientEntity] menjadi model domain [Ingredient].
 */
fun RecipeIngredientEntity.toDomain(): Ingredient = Ingredient(
    id = id,
    recipeKey = recipeKey,
    position = position,
    name = name,
    nameKey = nameKey,
    nameId = nameId,
    measure = measure,
    measureId = measureId
)

/**
 * Mengubah model domain [Ingredient] menjadi [RecipeIngredientEntity].
 */
fun Ingredient.toEntity(): RecipeIngredientEntity = RecipeIngredientEntity(
    id = id,
    recipeKey = recipeKey,
    position = position,
    name = name,
    nameKey = nameKey,
    nameId = nameId,
    measure = measure,
    measureId = measureId
)

private fun String?.toTagList(): List<String> = this
    ?.split(",")
    ?.map { it.trim() }
    ?.filter { it.isNotEmpty() }
    .orEmpty()

private fun String?.toLineList(): List<String> = this
    ?.split("\n")
    ?.map { it.trim() }
    ?.filter { it.isNotEmpty() }
    .orEmpty()
