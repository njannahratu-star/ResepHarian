package com.resepharian.app.data.remote.mealdb

import com.resepharian.app.data.remote.mealdb.dto.MealDto
import com.resepharian.app.data.remote.mealdb.dto.MealFilterResponse
import com.resepharian.app.data.remote.mealdb.dto.MealSummaryDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MealMapperTest {

    @Test
    fun `bahan dengan nama kosong atau hanya spasi dibuang`() {
        val dto = MealDto(
            idMeal = "52771",
            strMeal = "Spicy Arrabiata Penne",
            strIngredient1 = "Penne",
            strMeasure1 = "200g",
            strIngredient2 = "",
            strMeasure2 = "1 tsp",
            strIngredient3 = "   ",
            strMeasure3 = "2 tbsp",
            strIngredient4 = null,
            strMeasure4 = "1 cup",
            strIngredient5 = "  Garlic Cloves  ",
            strMeasure5 = " 2 cloves "
        )

        val mapped = MealMapper.toRecipeWithIngredients(dto, fetchedAt = 12_345L)

        assertEquals(2, mapped.ingredients.size)
        assertEquals("Penne", mapped.ingredients[0].name)
        assertEquals(1, mapped.ingredients[0].position)
        assertEquals("Garlic Cloves", mapped.ingredients[1].name)
        assertEquals("garlic clove", mapped.ingredients[1].nameKey)
        assertEquals("2 cloves", mapped.ingredients[1].measure)
        assertEquals(2, mapped.ingredients[1].position)
    }

    @Test
    fun `takaran null atau hanya spasi menjadi string kosong`() {
        val dto = MealDto(
            idMeal = "52772",
            strMeal = "Teriyaki Chicken",
            strIngredient1 = "Salt",
            strMeasure1 = null,
            strIngredient2 = "Pepper",
            strMeasure2 = "   "
        )

        val mapped = MealMapper.toRecipeWithIngredients(dto, fetchedAt = 1_000L)

        assertEquals(2, mapped.ingredients.size)
        assertEquals("", mapped.ingredients[0].measure)
        assertEquals("", mapped.ingredients[1].measure)
    }

    @Test
    fun `seluruh 20 bahan terisi terbaca semua dengan posisi berurutan`() {
        val dto = MealDto(
            idMeal = "52999",
            strMeal = "Complete Meal",
            strIngredient1 = "Ing1", strMeasure1 = "1",
            strIngredient2 = "Ing2", strMeasure2 = "2",
            strIngredient3 = "Ing3", strMeasure3 = "3",
            strIngredient4 = "Ing4", strMeasure4 = "4",
            strIngredient5 = "Ing5", strMeasure5 = "5",
            strIngredient6 = "Ing6", strMeasure6 = "6",
            strIngredient7 = "Ing7", strMeasure7 = "7",
            strIngredient8 = "Ing8", strMeasure8 = "8",
            strIngredient9 = "Ing9", strMeasure9 = "9",
            strIngredient10 = "Ing10", strMeasure10 = "10",
            strIngredient11 = "Ing11", strMeasure11 = "11",
            strIngredient12 = "Ing12", strMeasure12 = "12",
            strIngredient13 = "Ing13", strMeasure13 = "13",
            strIngredient14 = "Ing14", strMeasure14 = "14",
            strIngredient15 = "Ing15", strMeasure15 = "15",
            strIngredient16 = "Ing16", strMeasure16 = "16",
            strIngredient17 = "Ing17", strMeasure17 = "17",
            strIngredient18 = "Ing18", strMeasure18 = "18",
            strIngredient19 = "Ing19", strMeasure19 = "19",
            strIngredient20 = "Ing20", strMeasure20 = "20"
        )

        val mapped = MealMapper.toRecipeWithIngredients(dto, fetchedAt = 5_000L)

        assertEquals(20, mapped.ingredients.size)
        assertEquals("Ing1", mapped.ingredients.first().name)
        assertEquals(1, mapped.ingredients.first().position)
        assertEquals("Ing20", mapped.ingredients.last().name)
        assertEquals(20, mapped.ingredients.last().position)
        assertEquals("20", mapped.ingredients.last().measure)
    }

    @Test
    fun `recipeKey berformat api idMeal dengan metadata default benar`() {
        val dto = MealDto(
            idMeal = "52771",
            strMeal = "  Spicy Arrabiata Penne  ",
            strCategory = "Vegetarian",
            strArea = "Italian",
            strTags = "",
            strInstructions = "Line 1\r\nLine 2",
            strMealThumb = "https://example.com/thumb.jpg",
            strYoutube = " ",
            strSource = null
        )

        val mapped = MealMapper.toRecipeWithIngredients(dto, fetchedAt = 99_000L)
        val recipe = mapped.recipe

        assertEquals("api:52771", recipe.recipeKey)
        assertEquals("API", recipe.source)
        assertEquals("52771", recipe.externalId)
        assertNull(recipe.ownerUid)
        assertEquals("Spicy Arrabiata Penne", recipe.title)
        assertEquals("en", recipe.originalLang)
        assertNull(recipe.titleId)
        assertEquals("Vegetarian", recipe.category)
        assertEquals("Italian", recipe.area)
        assertNull(recipe.tags)
        assertEquals("Line 1\nLine 2", recipe.instructions)
        assertNull(recipe.youtubeUrl)
        assertNull(recipe.sourceUrl)
        assertEquals(99_000L, recipe.fetchedAt)
        assertNull(recipe.uid)
        assertEquals(99_000L, recipe.updatedAt)
        assertEquals(0, recipe.isDeleted)
        assertEquals(0, recipe.syncState)
    }

    @Test
    fun `hasil filter dipetakan ke RecipeSummary dan meals null menjadi list kosong`() {
        val response = MealFilterResponse(
            meals = listOf(
                MealSummaryDto(
                    idMeal = "52874",
                    strMeal = "  Beef and Mustard Pie ",
                    strMealThumb = "https://example.com/pie.jpg"
                )
            )
        )

        val summaries = MealMapper.toSummaryList(response)
        val emptySummaries = MealMapper.toSummaryList(MealFilterResponse(meals = null))

        assertEquals(1, summaries.size)
        assertEquals("api:52874", summaries[0].recipeKey)
        assertEquals("52874", summaries[0].externalId)
        assertEquals("Beef and Mustard Pie", summaries[0].title)
        assertEquals("https://example.com/pie.jpg", summaries[0].thumbUrl)
        assertTrue(emptySummaries.isEmpty())
    }
}
