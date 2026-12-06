package com.resepharian.app.data.translation

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.data.local.dao.TranslationCacheDao
import com.resepharian.app.data.local.entity.TranslationCacheEntity
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class CachedTranslatorTest {

    @Test
    fun `urutan kamus lalu ML Kit lalu teks asli jika gagal`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeDao = FakeTranslationCacheDao()
        val fakeDictionary = FakeDictionaryLookup(
            enToId = mapOf("Garlic" to "Bawang putih"),
            idToEn = mapOf("ayam" to "chicken")
        )
        val fakeMachine = FakeMachineTranslator(
            enToId = mapOf("Boil the water" to "Rebus airnya"),
            enToIdErrorFor = mapOf("Simmer slowly" to AppError.Network)
        )
        val translator = CachedTranslator(
            dictionaryLookup = fakeDictionary,
            machineTranslator = fakeMachine,
            translationCacheDao = fakeDao,
            dispatcherProvider = testDispatcherProvider(dispatcher),
            nowMillisProvider = { 10_000L }
        )

        // 1. Kamus menang dan tidak memanggil ML Kit
        val fromDict = translator.toIndonesian("Garlic")
        assertEquals("Bawang putih", fromDict.text)
        assertFalse(fromDict.modelUnavailable)
        assertEquals(0, fakeMachine.enToIdCalls)

        // 2. Tidak ada di kamus -> ML Kit dipanggil
        val fromMlKit = translator.toIndonesian("Boil the water")
        assertEquals("Rebus airnya", fromMlKit.text)
        assertFalse(fromMlKit.modelUnavailable)
        assertEquals(1, fakeMachine.enToIdCalls)

        // 3. Tidak ada di kamus & ML Kit gagal -> teks asli dikembalikan dan ditandai modelUnavailable
        val fallback = translator.toIndonesian("Simmer slowly")
        assertEquals("Simmer slowly", fallback.text)
        assertTrue(fallback.modelUnavailable)
        assertEquals(2, fakeMachine.enToIdCalls)
        // Kegagalan tidak disimpan ke cache
        val failedKey = CachedTranslator.computeCacheKey(CachedTranslator.PAIR_EN_TO_ID, "Simmer slowly")
        assertEquals(null, fakeDao.getByKey(failedKey))
    }

    @Test
    fun `terjemahan kedua kali diambil dari cache tanpa memanggil kamus atau ML Kit`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeDao = FakeTranslationCacheDao()
        val fakeDictionary = FakeDictionaryLookup()
        val fakeMachine = FakeMachineTranslator(
            enToId = mapOf("Cook until golden brown" to "Masak hingga kuning keemasan")
        )
        val translator = CachedTranslator(
            dictionaryLookup = fakeDictionary,
            machineTranslator = fakeMachine,
            translationCacheDao = fakeDao,
            dispatcherProvider = testDispatcherProvider(dispatcher),
            nowMillisProvider = { 12_345L }
        )

        val first = translator.toIndonesian("Cook until golden brown")
        val second = translator.toIndonesian("Cook until golden brown")

        assertEquals("Masak hingga kuning keemasan", first.text)
        assertEquals("Masak hingga kuning keemasan", second.text)
        assertEquals(1, fakeMachine.enToIdCalls)
        assertEquals(1, fakeDictionary.enToIdCalls)
        assertEquals(2, fakeDao.getByKeyCalls)

        val expectedKey = CachedTranslator.computeCacheKey(
            languagePair = CachedTranslator.PAIR_EN_TO_ID,
            text = "Cook until golden brown"
        )
        assertEquals(64, expectedKey.length)
        assertEquals("Masak hingga kuning keemasan", fakeDao.getByKey(expectedKey)?.translatedText)
    }

    @Test
    fun `kunci cache SHA-256 membedakan pasangan bahasa dan huruf besar kecil`() {
        val enToIdUpper = CachedTranslator.computeCacheKey(CachedTranslator.PAIR_EN_TO_ID, "Garlic")
        val enToIdLower = CachedTranslator.computeCacheKey(CachedTranslator.PAIR_EN_TO_ID, "garlic")
        val idToEnUpper = CachedTranslator.computeCacheKey(CachedTranslator.PAIR_ID_TO_EN, "Garlic")

        assertEquals(64, enToIdUpper.length)
        assertNotEquals(enToIdUpper, enToIdLower)
        assertNotEquals(enToIdUpper, idToEnUpper)
    }

    @Test
    fun `integrasi DictionaryTranslator asli menerjemahkan Garlic ke Bawang putih dan menyimpannya ke cache`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val fakeDao = FakeTranslationCacheDao()
            val dictionaryTranslator = DictionaryTranslator(
                openAsset = { fileName -> locateAsset(fileName).inputStream() },
                dispatcherProvider = testDispatcherProvider(dispatcher)
            )
            val fakeMachine = FakeMachineTranslator()
            val translator = CachedTranslator(
                dictionaryLookup = dictionaryTranslator,
                machineTranslator = fakeMachine,
                translationCacheDao = fakeDao,
                dispatcherProvider = testDispatcherProvider(dispatcher),
                nowMillisProvider = { 99_000L }
            )

            val first = translator.toIndonesian("Garlic")
            val second = translator.toIndonesian("Garlic")

            assertEquals("Bawang putih", first.text)
            assertEquals("Bawang putih", second.text)
            assertFalse(first.modelUnavailable)
            assertEquals(0, fakeMachine.enToIdCalls)
            assertEquals(1, fakeDao.upsertCalls)
        }

    @Test
    fun `kegagalan cache DAO tidak menggagalkan proses terjemahan`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val brokenDao = object : TranslationCacheDao {
            override suspend fun getByKey(key: String): TranslationCacheEntity? {
                throw IllegalStateException("db read failed")
            }

            override suspend fun upsert(entry: TranslationCacheEntity) {
                throw IllegalStateException("db write failed")
            }

            override suspend fun clearAll(): Int = 0
        }
        val translator = CachedTranslator(
            dictionaryLookup = FakeDictionaryLookup(enToId = mapOf("Garlic" to "Bawang putih")),
            machineTranslator = FakeMachineTranslator(),
            translationCacheDao = brokenDao,
            dispatcherProvider = testDispatcherProvider(dispatcher)
        )

        val result = translator.toIndonesian("Garlic")

        assertEquals("Bawang putih", result.text)
        assertFalse(result.modelUnavailable)
    }

    private class FakeDictionaryLookup(
        private val enToId: Map<String, String> = emptyMap(),
        private val idToEn: Map<String, String> = emptyMap()
    ) : DictionaryLookup {
        var enToIdCalls = 0
        var idToEnCalls = 0

        override suspend fun lookupEnglish(text: String): String? {
            idToEnCalls++
            return idToEn[text]
        }

        override suspend fun lookupIndonesian(text: String): String? {
            enToIdCalls++
            return enToId[text]
        }
    }

    private class FakeMachineTranslator(
        private val enToId: Map<String, String> = emptyMap(),
        private val idToEn: Map<String, String> = emptyMap(),
        private val enToIdErrorFor: Map<String, AppError> = emptyMap(),
        private val idToEnErrorFor: Map<String, AppError> = emptyMap()
    ) : MachineTranslator {
        var enToIdCalls = 0
        var idToEnCalls = 0

        override suspend fun translateToEnglish(text: String): AppResult<String> {
            idToEnCalls++
            idToEnErrorFor[text]?.let { return AppResult.Error(it) }
            return AppResult.Success(idToEn[text] ?: text)
        }

        override suspend fun translateToIndonesian(text: String): AppResult<String> {
            enToIdCalls++
            enToIdErrorFor[text]?.let { return AppResult.Error(it) }
            return AppResult.Success(enToId[text] ?: text)
        }
    }

    private class FakeTranslationCacheDao : TranslationCacheDao {
        private val entries = linkedMapOf<String, TranslationCacheEntity>()
        var getByKeyCalls = 0
        var upsertCalls = 0

        override suspend fun getByKey(key: String): TranslationCacheEntity? {
            getByKeyCalls++
            return entries[key]
        }

        override suspend fun upsert(entry: TranslationCacheEntity) {
            upsertCalls++
            entries[entry.key] = entry
        }

        override suspend fun clearAll(): Int {
            val size = entries.size
            entries.clear()
            return size
        }
    }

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
