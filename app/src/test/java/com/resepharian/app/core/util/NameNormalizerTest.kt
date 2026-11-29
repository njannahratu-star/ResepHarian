package com.resepharian.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Test

class NameNormalizerTest {

    @Test
    fun `Chicken Breast dan Chicken Breasts menghasilkan nilai yang sama`() {
        assertEquals(
            NameNormalizer.normalize("Chicken Breast"),
            NameNormalizer.normalize("Chicken Breasts")
        )
        assertEquals("chicken breast", NameNormalizer.normalize("Chicken Breasts"))
    }

    @Test
    fun `spasi berlebih pada Olive Oil dirapikan menjadi olive oil`() {
        assertEquals("olive oil", NameNormalizer.normalize("  Olive   Oil "))
    }

    @Test
    fun `tanda baca pada Salt dihapus menjadi salt`() {
        assertEquals("salt", NameNormalizer.normalize("Salt."))
    }

    @Test
    fun `Tomatoes disingularisasi menjadi tomato`() {
        assertEquals("tomato", NameNormalizer.normalize("Tomatoes"))
        assertEquals("berry", NameNormalizer.normalize("Berries"))
    }

    @Test
    fun `Molasses dan Lemongrass tidak rusak saat normalisasi`() {
        assertEquals("molasses", NameNormalizer.normalize("Molasses"))
        assertEquals("lemongrass", NameNormalizer.normalize("Lemongrass"))
        assertEquals("asparagus", NameNormalizer.normalize("Asparagus"))
    }

    @Test
    fun `peta alias memetakan sinonim bahan setelah singularisasi`() {
        assertEquals("spring onion", NameNormalizer.normalize("Green Onions"))
        assertEquals("spring onion", NameNormalizer.normalize("Scallions"))
        assertEquals("coriander", NameNormalizer.normalize("Cilantro"))
        assertEquals("courgette", NameNormalizer.normalize("Zucchini"))
    }
}
