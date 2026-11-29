package com.resepharian.app.data.local.mapper

import com.resepharian.app.data.local.entity.RecipeEntity
import com.resepharian.app.data.local.entity.RecipeIngredientEntity
import com.resepharian.app.data.local.entity.ShoppingItemEntity
import com.resepharian.app.data.local.entity.ShoppingItemSourceEntity
import com.resepharian.app.data.local.entity.ShoppingRecipeEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LocalMapperTest {

    @Test
    fun `mapper resep dari entity ke domain dan domain ke entity mempertahankan nilai field`() {
        val entity = RecipeEntity(
            recipeKey = "user:abc-123",
            source = "USER",
            externalId = null,
            ownerUid = "uid-1",
            title = "Soto Ayam",
            originalLang = "id",
            titleId = "Soto Ayam",
            category = "Soup",
            area = "Indonesian",
            tags = "Chicken,Warm",
            instructions = "Rebus ayam\nSajikan hangat",
            instructionsId = "Rebus ayam\nSajikan hangat",
            thumbUrl = "https://example.com/soto.jpg",
            youtubeUrl = null,
            sourceUrl = null,
            fetchedAt = null,
            uid = "uid-1",
            updatedAt = 50_000L,
            isDeleted = 0,
            syncState = 1
        )
        val ingredientEntities = listOf(
            RecipeIngredientEntity(
                id = 1L,
                recipeKey = "user:abc-123",
                position = 1,
                name = "Ayam",
                nameKey = "ayam",
                nameId = "Ayam",
                measure = "500 g",
                measureId = "500 g"
            )
        )

        val domain = entity.toDomain(ingredientEntities)
        val backToEntity = domain.toEntity(syncState = 1)
        val backToIngredients = domain.ingredients.map { it.toEntity() }

        assertEquals(entity, backToEntity)
        assertEquals(ingredientEntities, backToIngredients)
    }

    @Test
    fun `mapper ShoppingItem mempertahankan source dengan shoppingRecipeId null sebagai item manual`() {
        val itemEntity = ShoppingItemEntity(
            id = "item-1",
            uid = "uid-1",
            nameKey = "garlic",
            displayName = "Bawang Putih",
            isChecked = 0,
            createdAt = 10_000L,
            updatedAt = 12_000L
        )
        val sources = listOf(
            ShoppingItemSourceEntity(
                id = "src-manual",
                itemId = "item-1",
                shoppingRecipeId = null,
                measureText = "3 siung",
                addedAt = 10_000L
            ),
            ShoppingItemSourceEntity(
                id = "src-recipe",
                itemId = "item-1",
                shoppingRecipeId = "sr-1",
                measureText = "2 siung",
                addedAt = 11_000L
            )
        )

        val domain = itemEntity.toDomain(sources)

        assertEquals(2, domain.sources.size)
        assertTrue(domain.sources[0].isManual)
        assertEquals(null, domain.sources[0].shoppingRecipeId)
        assertFalse(domain.sources[1].isManual)
        assertEquals("sr-1", domain.sources[1].shoppingRecipeId)
        assertEquals(itemEntity, domain.toEntity())

        val shoppingRecipeEntity = ShoppingRecipeEntity(
            id = "sr-1",
            uid = "uid-1",
            recipeKey = "api:52771",
            multiplier = 2.0,
            addedAt = 10_000L,
            updatedAt = 10_000L
        )
        assertEquals(shoppingRecipeEntity, shoppingRecipeEntity.toDomain().toEntity())
    }

    @Test
    fun `paket domain tidak mengimpor android room retrofit firebase atau mlkit`() {
        val domainDir = locateDomainDirectory()
        val kotlinFiles = domainDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue("File domain harus ditemukan", kotlinFiles.isNotEmpty())

        val forbiddenPrefixes = listOf(
            "import android.",
            "import androidx.room.",
            "import retrofit2.",
            "import com.google.firebase.",
            "import com.google.mlkit."
        )

        for (file in kotlinFiles) {
            val lines = file.readLines(Charsets.UTF_8)
            for (line in lines) {
                val trimmed = line.trim()
                for (prefix in forbiddenPrefixes) {
                    assertFalse(
                        "File domain ${file.name} tidak boleh memiliki impor terlarang: $trimmed",
                        trimmed.startsWith(prefix)
                    )
                }
            }
        }
    }

    private fun locateDomainDirectory(): File {
        val candidates = listOf(
            File("src/main/java/com/resepharian/app/domain"),
            File("app/src/main/java/com/resepharian/app/domain")
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("Direktori domain tidak ditemukan di jalur relatif proyek")
    }
}
