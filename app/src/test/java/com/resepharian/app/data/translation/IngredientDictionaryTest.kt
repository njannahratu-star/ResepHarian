package com.resepharian.app.data.translation

import com.resepharian.app.core.util.NameNormalizer
import com.squareup.moshi.JsonReader
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class IngredientDictionaryTest {

    @Test
    fun `JSON kamus bahan valid tepat 150 entri dan tidak ada kunci ganda`() {
        val entries = parseDictionaryWithUniqueKeys()
        assertEquals(150, entries.size)
        assertEquals("ayam", entries["chicken"])
        assertEquals("wortel", entries["carrot"])
        assertEquals("garam", entries["salt"])
        assertEquals("gula", entries["sugar"])
        assertEquals("lada", entries["pepper"])
        assertEquals("minyak", entries["oil"])
        assertEquals("tepung terigu", entries["flour"])
        assertEquals("beras", entries["rice"])
        assertEquals("susu", entries["milk"])
        assertEquals("kecap asin", entries["soy sauce"])
    }

    @Test
    fun `setiap kunci kamus bahan sudah dalam bentuk NameNormalizer normalize`() {
        val entries = parseDictionaryWithUniqueKeys()

        for (key in entries.keys) {
            assertEquals(
                "Kunci '$key' belum sesuai hasil NameNormalizer.normalize",
                NameNormalizer.normalize(key),
                key
            )
        }
    }

    @Test
    fun `nilai kamus bahan tidak kosong dan tidak ada spasi awal atau akhir`() {
        val entries = parseDictionaryWithUniqueKeys()

        for ((key, value) in entries) {
            assertTrue("Nilai untuk '$key' tidak boleh kosong", value.isNotBlank())
            assertEquals(
                "Nilai untuk '$key' tidak boleh ada spasi di awal atau akhir",
                value.trim(),
                value
            )
        }
    }

    private fun parseDictionaryWithUniqueKeys(): Map<String, String> {
        val assetFile = locateAssetFile()
        val rawJson = assetFile.readText(Charsets.UTF_8)
        val buffer = Buffer().writeUtf8(rawJson)
        val reader = JsonReader.of(buffer)

        val entries = linkedMapOf<String, String>()
        reader.beginObject()
        while (reader.hasNext()) {
            val key = reader.nextName()
            val value = reader.nextString()
            val previous = entries.put(key, value)
            assertTrue("Ditemukan kunci ganda di kamus bahan: '$key'", previous == null)
        }
        reader.endObject()
        assertEquals(JsonReader.Token.END_DOCUMENT, reader.peek())
        reader.close()
        return entries
    }

    private fun locateAssetFile(): File {
        val candidates = listOf(
            File("src/main/assets/dictionary_ingredients_id.json"),
            File("app/src/main/assets/dictionary_ingredients_id.json")
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("File dictionary_ingredients_id.json tidak ditemukan di jalur relatif proyek")
    }
}
