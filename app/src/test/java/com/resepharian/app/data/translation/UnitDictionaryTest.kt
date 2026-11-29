package com.resepharian.app.data.translation

import com.squareup.moshi.JsonReader
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

class UnitDictionaryTest {

    @Test
    fun `JSON kamus satuan valid dan tidak memiliki kunci ganda`() {
        val entries = parseDictionaryWithUniqueKeys()
        assertTrue("Kamus satuan tidak boleh kosong", entries.isNotEmpty())
    }

    @Test
    fun `file kamus satuan terbaca dan memetakan contoh wajib dengan benar`() {
        val entries = parseDictionaryWithUniqueKeys()

        assertEquals("cangkir", entries["cup"])
        assertEquals("sdm", entries["tbsp"])
        assertEquals("sdt", entries["tsp"])
        assertEquals("sejumput", entries["pinch"])
        assertEquals("siung", entries["clove"])
        assertEquals("siung", entries["cloves"])
        assertEquals("iris", entries["slice"])
        assertEquals("iris", entries["slices"])
        assertEquals("kaleng", entries["can"])
        assertEquals("genggam", entries["handful"])
        assertEquals("ikat", entries["bunch"])
        assertEquals("secukupnya", entries["to taste"])
    }

    @Test
    fun `semua kunci huruf kecil tanpa spasi ujung dan nilai tidak kosong`() {
        val entries = parseDictionaryWithUniqueKeys()

        for ((key, value) in entries) {
            assertEquals("Kunci harus huruf kecil: '$key'", key.lowercase(Locale.ROOT), key)
            assertEquals("Kunci tidak boleh ada spasi di awal/akhir: '$key'", key.trim(), key)
            assertTrue("Kunci tidak boleh kosong", key.isNotEmpty())
            assertTrue("Nilai untuk '$key' tidak boleh kosong", value.isNotBlank())
            assertEquals("Nilai tidak boleh ada spasi di awal/akhir: '$value'", value.trim(), value)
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
            assertTrue("Ditemukan kunci ganda di kamus satuan: '$key'", previous == null)
        }
        reader.endObject()
        assertEquals(JsonReader.Token.END_DOCUMENT, reader.peek())
        reader.close()
        return entries
    }

    private fun locateAssetFile(): File {
        val candidates = listOf(
            File("src/main/assets/dictionary_units_id.json"),
            File("app/src/main/assets/dictionary_units_id.json")
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("File dictionary_units_id.json tidak ditemukan di jalur relatif proyek")
    }
}
