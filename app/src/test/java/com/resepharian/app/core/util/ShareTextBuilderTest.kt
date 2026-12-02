package com.resepharian.app.core.util

import com.resepharian.app.domain.model.ShoppingItem
import com.resepharian.app.domain.model.ShoppingItemSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ShareTextBuilderTest {

    @Test
    fun `format teks sesuai contoh dengan tanggal Indonesia dan gabungan takaran`() {
        val items = listOf(
            ShoppingItem(
                id = "item-1",
                uid = "uid-a",
                nameKey = "garlic",
                displayName = "Bawang putih",
                isChecked = false,
                createdAt = 100L,
                updatedAt = 100L,
                sources = listOf(
                    ShoppingItemSource("s1", "item-1", "sr-1", "2 siung", 100L),
                    ShoppingItemSource("s2", "item-1", "sr-2", "1 sdt", 200L)
                )
            )
        )

        val actual = ShareTextBuilder.build(
            items = items,
            date = LocalDate.of(2026, 11, 4)
        )

        val expected = """
            Daftar Belanja ResepHarian
            4 November 2026
            - Bawang putih: 2 siung + 1 sdt
        """.trimIndent()

        assertEquals(expected, actual)
    }

    @Test
    fun `item tercentang tidak ikut dalam teks bagikan`() {
        val items = listOf(
            ShoppingItem(
                id = "item-1",
                uid = "uid-a",
                nameKey = "garlic",
                displayName = "Bawang putih",
                isChecked = false,
                createdAt = 100L,
                updatedAt = 100L,
                sources = listOf(
                    ShoppingItemSource("s1", "item-1", "sr-1", "2 siung", 100L)
                )
            ),
            ShoppingItem(
                id = "item-2",
                uid = "uid-a",
                nameKey = "salt",
                displayName = "Garam",
                isChecked = true,
                createdAt = 200L,
                updatedAt = 200L,
                sources = listOf(
                    ShoppingItemSource("s2", "item-2", null, "1 sdt", 200L)
                )
            )
        )

        val actual = ShareTextBuilder.build(
            items = items,
            date = LocalDate.of(2026, 1, 15)
        )

        val expected = """
            Daftar Belanja ResepHarian
            15 Januari 2026
            - Bawang putih: 2 siung
        """.trimIndent()

        assertEquals(expected, actual)
    }

    @Test
    fun `daftar kosong atau seluruh item tercentang mengembalikan null`() {
        assertNull(ShareTextBuilder.build(emptyList(), LocalDate.of(2026, 11, 4)))

        val allChecked = listOf(
            ShoppingItem(
                id = "item-1",
                uid = "uid-a",
                nameKey = "salt",
                displayName = "Garam",
                isChecked = true,
                createdAt = 100L,
                updatedAt = 100L,
                sources = listOf(
                    ShoppingItemSource("s1", "item-1", null, "", 100L)
                )
            )
        )

        assertNull(ShareTextBuilder.build(allChecked, LocalDate.of(2026, 11, 4)))
    }

    @Test
    fun `takaran kosong diformat sebagai secukupnya pada teks bagikan`() {
        val items = listOf(
            ShoppingItem(
                id = "item-1",
                uid = "uid-a",
                nameKey = "salt",
                displayName = "Garam",
                isChecked = false,
                createdAt = 100L,
                updatedAt = 100L,
                sources = listOf(
                    ShoppingItemSource("s1", "item-1", null, "   ", 100L)
                )
            )
        )

        val actual = ShareTextBuilder.build(
            items = items,
            date = LocalDate.of(2026, 5, 9)
        )

        val expected = """
            Daftar Belanja ResepHarian
            9 Mei 2026
            - Garam: secukupnya
        """.trimIndent()

        assertEquals(expected, actual)
    }
}
