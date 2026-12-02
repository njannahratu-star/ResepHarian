package com.resepharian.app.core.util

import com.resepharian.app.domain.model.Ingredient
import com.resepharian.app.domain.model.Recipe

/**
 * Bidang input yang divalidasi pada resep buatan pengguna (BR-23).
 */
enum class RecipeValidationField {
    TITLE,
    INGREDIENTS_COUNT,
    INGREDIENT_NAME,
    STEPS_COUNT,
    STEP_TEXT
}

/**
 * Kesalahan validasi terstruktur untuk form dan repository resep buatan pengguna.
 */
data class RecipeValidationError(
    val field: RecipeValidationField,
    val message: String,
    val index: Int? = null
)

/**
 * Validator murni untuk aturan bisnis BR-23 resep buatan pengguna.
 */
object RecipeValidator {

    const val MIN_TITLE_LENGTH = 3
    const val MAX_TITLE_LENGTH = 80
    const val MIN_INGREDIENTS = 1
    const val MAX_INGREDIENTS = 40
    const val MIN_INGREDIENT_NAME_LENGTH = 1
    const val MAX_INGREDIENT_NAME_LENGTH = 60
    const val MIN_STEPS = 1
    const val MAX_STEPS = 30
    const val MIN_STEP_LENGTH = 1
    const val MAX_STEP_LENGTH = 500

    const val ERROR_TITLE_LENGTH = "Judul 3–80 karakter"
    const val ERROR_INGREDIENTS_MIN = "Minimal 1 bahan"
    const val ERROR_INGREDIENTS_MAX = "Maksimal 40 bahan"
    const val ERROR_INGREDIENT_NAME_EMPTY = "Nama bahan wajib diisi"
    const val ERROR_INGREDIENT_NAME_TOO_LONG = "Nama bahan maksimal 60 karakter"
    const val ERROR_STEPS_MIN = "Langkah wajib diisi"
    const val ERROR_STEPS_MAX = "Maksimal 30 langkah"
    const val ERROR_STEP_EMPTY = "Langkah wajib diisi"
    const val ERROR_STEP_TOO_LONG = "Langkah maksimal 500 karakter"

    fun validateTitle(title: String): RecipeValidationError? {
        val length = title.trim().length
        return if (length in MIN_TITLE_LENGTH..MAX_TITLE_LENGTH) {
            null
        } else {
            RecipeValidationError(
                field = RecipeValidationField.TITLE,
                message = ERROR_TITLE_LENGTH
            )
        }
    }

    fun validateIngredients(ingredients: List<Ingredient>): RecipeValidationError? {
        if (ingredients.size < MIN_INGREDIENTS) {
            return RecipeValidationError(
                field = RecipeValidationField.INGREDIENTS_COUNT,
                message = ERROR_INGREDIENTS_MIN
            )
        }
        if (ingredients.size > MAX_INGREDIENTS) {
            return RecipeValidationError(
                field = RecipeValidationField.INGREDIENTS_COUNT,
                message = ERROR_INGREDIENTS_MAX
            )
        }
        ingredients.forEachIndexed { index, ingredient ->
            val nameError = validateIngredientName(ingredient.name, index)
            if (nameError != null) return nameError
        }
        return null
    }

    fun validateIngredientName(name: String, index: Int? = null): RecipeValidationError? {
        val trimmed = name.trim()
        return when {
            trimmed.length < MIN_INGREDIENT_NAME_LENGTH -> RecipeValidationError(
                field = RecipeValidationField.INGREDIENT_NAME,
                message = ERROR_INGREDIENT_NAME_EMPTY,
                index = index
            )

            trimmed.length > MAX_INGREDIENT_NAME_LENGTH -> RecipeValidationError(
                field = RecipeValidationField.INGREDIENT_NAME,
                message = ERROR_INGREDIENT_NAME_TOO_LONG,
                index = index
            )

            NameNormalizer.normalize(trimmed).isEmpty() -> RecipeValidationError(
                field = RecipeValidationField.INGREDIENT_NAME,
                message = ERROR_INGREDIENT_NAME_EMPTY,
                index = index
            )

            else -> null
        }
    }

    fun validateSteps(steps: List<String>): RecipeValidationError? {
        if (steps.size < MIN_STEPS) {
            return RecipeValidationError(
                field = RecipeValidationField.STEPS_COUNT,
                message = ERROR_STEPS_MIN
            )
        }
        if (steps.size > MAX_STEPS) {
            return RecipeValidationError(
                field = RecipeValidationField.STEPS_COUNT,
                message = ERROR_STEPS_MAX
            )
        }
        steps.forEachIndexed { index, step ->
            val stepError = validateStep(step, index)
            if (stepError != null) return stepError
        }
        return null
    }

    fun validateStep(step: String, index: Int? = null): RecipeValidationError? {
        val trimmed = step.trim()
        return when {
            trimmed.length < MIN_STEP_LENGTH -> RecipeValidationError(
                field = RecipeValidationField.STEP_TEXT,
                message = ERROR_STEP_EMPTY,
                index = index
            )

            trimmed.length > MAX_STEP_LENGTH -> RecipeValidationError(
                field = RecipeValidationField.STEP_TEXT,
                message = ERROR_STEP_TOO_LONG,
                index = index
            )

            else -> null
        }
    }

    fun validate(recipe: Recipe): RecipeValidationError? =
        validateTitle(recipe.title)
            ?: validateIngredients(recipe.ingredients)
            ?: validateSteps(recipe.instructions)
}
