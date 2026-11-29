package com.resepharian.app.data.local.mapper

import com.resepharian.app.data.local.entity.ShoppingItemEntity
import com.resepharian.app.data.local.entity.ShoppingItemSourceEntity
import com.resepharian.app.data.local.entity.ShoppingRecipeEntity
import com.resepharian.app.domain.model.ShoppingItem
import com.resepharian.app.domain.model.ShoppingItemSource
import com.resepharian.app.domain.model.ShoppingRecipe

/**
 * Mengubah [ShoppingRecipeEntity] menjadi model domain [ShoppingRecipe].
 */
fun ShoppingRecipeEntity.toDomain(): ShoppingRecipe = ShoppingRecipe(
    id = id,
    uid = uid,
    recipeKey = recipeKey,
    multiplier = multiplier,
    addedAt = addedAt,
    updatedAt = updatedAt
)

/**
 * Mengubah model domain [ShoppingRecipe] menjadi [ShoppingRecipeEntity].
 */
fun ShoppingRecipe.toEntity(
    isDeleted: Int = 0,
    syncState: Int = 0
): ShoppingRecipeEntity = ShoppingRecipeEntity(
    id = id,
    uid = uid,
    recipeKey = recipeKey,
    multiplier = multiplier,
    addedAt = addedAt,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
    syncState = syncState
)

/**
 * Mengubah [ShoppingItemSourceEntity] menjadi model domain [ShoppingItemSource].
 */
fun ShoppingItemSourceEntity.toDomain(): ShoppingItemSource = ShoppingItemSource(
    id = id,
    itemId = itemId,
    shoppingRecipeId = shoppingRecipeId,
    measureText = measureText,
    addedAt = addedAt
)

/**
 * Mengubah model domain [ShoppingItemSource] menjadi [ShoppingItemSourceEntity].
 */
fun ShoppingItemSource.toEntity(): ShoppingItemSourceEntity = ShoppingItemSourceEntity(
    id = id,
    itemId = itemId,
    shoppingRecipeId = shoppingRecipeId,
    measureText = measureText,
    addedAt = addedAt
)

/**
 * Mengubah [ShoppingItemEntity] beserta [sources]-nya menjadi model domain [ShoppingItem].
 */
fun ShoppingItemEntity.toDomain(
    sources: List<ShoppingItemSourceEntity> = emptyList()
): ShoppingItem = ShoppingItem(
    id = id,
    uid = uid,
    nameKey = nameKey,
    displayName = displayName,
    isChecked = isChecked != 0,
    createdAt = createdAt,
    updatedAt = updatedAt,
    sources = sources.map { it.toDomain() }
)

/**
 * Mengubah model domain [ShoppingItem] menjadi [ShoppingItemEntity].
 */
fun ShoppingItem.toEntity(
    isDeleted: Int = 0,
    syncState: Int = 0
): ShoppingItemEntity = ShoppingItemEntity(
    id = id,
    uid = uid,
    nameKey = nameKey,
    displayName = displayName,
    isChecked = if (isChecked) 1 else 0,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
    syncState = syncState
)
