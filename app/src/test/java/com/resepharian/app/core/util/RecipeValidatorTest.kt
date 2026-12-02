package com.resepharian.app.core.util

import com.resepharian.app.domain.model.Ingredient
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.model.RecipeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RecipeValidatorTest {

    @Test
    fun `judul 2 dan 81 karakter ditolak sedangkan batas 3 dan 80 karakter diterima`() {
        val shortTitleError = RecipeValidator.validate(sampleRecipe(title = "Ab"))
        assertNotNull(shortTitleError)
        assertEquals(RecipeValidationField.TITLE, shortTitleError?.field)
        assertEquals(RecipeValidator.ERROR_TITLE_LENGTH, shortTitleError?.message)

        val longTitleError = RecipeValidator.validate(sampleRecipe(title = "a".repeat(81)))
        assertNotNull(longTitleError)
        assertEquals(RecipeValidationField.TITLE, longTitleError?.field)
        assertEquals(RecipeValidator.ERROR_TITLE_LENGTH, longTitleError?.message)

        assertNull(RecipeValidator.validate(sampleRecipe(title = "  Abc  ")))
        assertNull(RecipeValidator.validate(sampleRecipe(title = "a".repeat(80))))
    }

    @Test
    fun `0 bahan dan 0 langkah ditolak serta 41 bahan ditolak`() {
        val emptyIngredients = RecipeValidator.validate(sampleRecipe(ingredients = emptyList()))
        assertEquals(RecipeValidationField.INGREDIENTS_COUNT, emptyIngredients?.field)
        assertEquals(RecipeValidator.ERROR_INGREDIENTS_MIN, emptyIngredients?.message)

        val tooManyIngredients = RecipeValidator.validate(
            sampleRecipe(
                ingredients = List(41) { index ->
                    Ingredient(
                        recipeKey = "",
                        position = index + 1,
                        name = "Bahan ${index + 1}",
                        nameKey = "bahan ${index + 1}"
                    )
                }
            )
        )
        assertEquals(RecipeValidationField.INGREDIENTS_COUNT, tooManyIngredients?.field)
        assertEquals(RecipeValidator.ERROR_INGREDIENTS_MAX, tooManyIngredients?.message)

        val emptySteps = RecipeValidator.validate(sampleRecipe(instructions = emptyList()))
        assertEquals(RecipeValidationField.STEPS_COUNT, emptySteps?.field)
        assertEquals(RecipeValidator.ERROR_STEPS_MIN, emptySteps?.message)

        assertNull(
            RecipeValidator.validate(
                sampleRecipe(
                    ingredients = List(40) { index ->
                        Ingredient(
                            recipeKey = "",
                            position = index + 1,
                            name = "Bahan ${index + 1}",
                            nameKey = "bahan ${index + 1}"
                        )
                    },
                    instructions = List(30) { index -> "Langkah ${index + 1}" }
                )
            )
        )
    }

    @Test
    fun `nama bahan dan panjang langkah di luar batas ditolak`() {
        val emptyIngredientName = RecipeValidator.validate(
            sampleRecipe(
                ingredients = listOf(Ingredient(recipeKey = "", position = 1, name = "   ", nameKey = ""))
            )
        )
        assertEquals(RecipeValidationField.INGREDIENT_NAME, emptyIngredientName?.field)
        assertEquals(RecipeValidator.ERROR_INGREDIENT_NAME_EMPTY, emptyIngredientName?.message)

        val longIngredientName = RecipeValidator.validate(
            sampleRecipe(
                ingredients = listOf(
                    Ingredient(recipeKey = "", position = 1, name = "b".repeat(61), nameKey = "")
                )
            )
        )
        assertEquals(RecipeValidationField.INGREDIENT_NAME, longIngredientName?.field)
        assertEquals(RecipeValidator.ERROR_INGREDIENT_NAME_TOO_LONG, longIngredientName?.message)

        val emptyStep = RecipeValidator.validate(sampleRecipe(instructions = listOf("   ")))
        assertEquals(RecipeValidationField.STEP_TEXT, emptyStep?.field)
        assertEquals(RecipeValidator.ERROR_STEP_EMPTY, emptyStep?.message)

        val longStep = RecipeValidator.validate(sampleRecipe(instructions = listOf("c".repeat(501))))
        assertEquals(RecipeValidationField.STEP_TEXT, longStep?.field)
        assertEquals(RecipeValidator.ERROR_STEP_TOO_LONG, longStep?.message)

        val tooManySteps = RecipeValidator.validate(
            sampleRecipe(instructions = List(31) { index -> "Langkah ${index + 1}" })
        )
        assertEquals(RecipeValidationField.STEPS_COUNT, tooManySteps?.field)
        assertEquals(RecipeValidator.ERROR_STEPS_MAX, tooManySteps?.message)
    }

    private fun sampleRecipe(
        title: String = "Soto Ayam",
        ingredients: List<Ingredient> = listOf(
            Ingredient(
                recipeKey = "",
                position = 1,
                name = "Ayam",
                nameKey = "ayam",
                measure = "500 g"
            )
        ),
        instructions: List<String> = listOf("Rebus ayam hingga empuk.")
    ): Recipe = Recipe(
        recipeKey = "",
        source = RecipeSource.USER,
        title = title,
        originalLang = "id",
        instructions = instructions,
        ingredients = ingredients
    )
}
