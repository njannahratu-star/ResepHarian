package com.resepharian.app.data.translation

import com.resepharian.app.core.common.DispatcherProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class DictionaryTranslatorTest {

    @Test
    fun `Garlic diterjemahkan menjadi Bawang putih lewat kamus bahan`() = runTest {
        val translator = createRealAssetsTranslator(StandardTestDispatcher(testScheduler))

        val result = translator.toIndonesian("Garlic")

        assertEquals("Bawang putih", result.text)
        assertEquals(false, result.modelUnavailable)
        assertEquals("bawang putih", translator.toIndonesian("garlic").text)
    }

    @Test
    fun `kamus bahan mendukung bentuk jamak alias dan kapitalisasi`() = runTest {
        val translator = createRealAssetsTranslator(StandardTestDispatcher(testScheduler))

        assertEquals("Dada ayam", translator.toIndonesian("Chicken Breasts").text)
        assertEquals("ketumbar", translator.toIndonesian("cilantro").text)
        assertEquals("Tomat", translator.toIndonesian("Tomatoes").text)
    }

    @Test
    fun `kamus satuan menerjemahkan satuan tunggal dan takaran berawalan angka`() = runTest {
        val translator = createRealAssetsTranslator(StandardTestDispatcher(testScheduler))

        assertEquals("sdm", translator.toIndonesian("tbsp").text)
        assertEquals("2 siung", translator.toIndonesian("2 cloves").text)
        assertEquals("1/2 cangkir", translator.toIndonesian("1/2 cup").text)
        assertEquals("Secukupnya", translator.toIndonesian("To taste").text)
    }

    @Test
    fun `lookupEnglish menerjemahkan bahan dan satuan Indonesia ke Inggris`() = runTest {
        val translator = createRealAssetsTranslator(StandardTestDispatcher(testScheduler))

        assertEquals("Garlic", translator.toEnglish("Bawang putih").text)
        assertEquals("garlic", translator.toEnglish("bawang putih").text)
        assertEquals("rice", translator.toEnglish("beras").text)
        assertEquals("squid", translator.toEnglish("cumi-cumi").text)
        assertEquals("cup", translator.toEnglish("cangkir").text)
        assertEquals("2 clove", translator.toEnglish("2 siung").text)
    }

    @Test
    fun `kata tidak dikenal atau kosong tidak melempar exception`() = runTest {
        val translator = createRealAssetsTranslator(StandardTestDispatcher(testScheduler))

        assertNull(translator.lookupIndonesian("Boil the water for 5 minutes"))
        assertNull(translator.lookupEnglish("tumis hingga harum"))
        assertNull(translator.lookupIndonesian("   "))
        assertEquals("   ", translator.toIndonesian("   ").text)
        assertEquals("Unknown dish", translator.toIndonesian("Unknown dish").text)
    }

    @Test
    fun `kegagalan membaca asset kamus ditangani tanpa melempar exception`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val translator = DictionaryTranslator(
            openAsset = { throw IOException("asset rusak") },
            dispatcherProvider = testDispatcherProvider(dispatcher)
        )

        assertNull(translator.lookupIndonesian("Garlic"))
        assertEquals("Garlic", translator.toIndonesian("Garlic").text)
    }

    private fun createRealAssetsTranslator(dispatcher: CoroutineDispatcher): DictionaryTranslator =
        DictionaryTranslator(
            openAsset = { fileName -> locateAsset(fileName).inputStream() },
            dispatcherProvider = testDispatcherProvider(dispatcher)
        )

    private fun locateAsset(fileName: String): File {
        val candidates = listOf(
            File("src/main/assets/$fileName"),
            File("app/src/main/assets/$fileName")
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("File aset $fileName tidak ditemukan")
    }

    private fun testDispatcherProvider(dispatcher: CoroutineDispatcher): DispatcherProvider =
        object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        }
}
