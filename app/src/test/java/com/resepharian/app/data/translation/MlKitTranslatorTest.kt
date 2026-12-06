package com.resepharian.app.data.translation

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MlKitTranslatorTest {

    @Test
    fun `model belum ada dan offline mengembalikan teks asli serta modelUnavailable true`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeClient = FakeMlKitClient(modelDownloaded = false)
        val translator = MlKitTranslator(
            mlKitClient = fakeClient,
            connectivityObserver = FakeConnectivityObserver(initialOnline = false),
            dispatcherProvider = testDispatcherProvider(dispatcher)
        )

        val result = translator.toIndonesian("Boil the water")

        assertEquals("Boil the water", result.text)
        assertTrue(result.modelUnavailable)
        assertEquals(0, fakeClient.downloadCalls)
        assertEquals(0, fakeClient.translateCalls)
    }

    @Test
    fun `model sudah ada dan offline tetap berhasil menerjemahkan`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeClient = FakeMlKitClient(
            modelDownloaded = true,
            translations = mapOf("Boil the water" to "Rebus airnya")
        )
        val translator = MlKitTranslator(
            mlKitClient = fakeClient,
            connectivityObserver = FakeConnectivityObserver(initialOnline = false),
            dispatcherProvider = testDispatcherProvider(dispatcher)
        )

        val result = translator.toIndonesian("Boil the water")

        assertEquals("Rebus airnya", result.text)
        assertFalse(result.modelUnavailable)
        assertEquals(0, fakeClient.downloadCalls)
        assertEquals(1, fakeClient.translateCalls)
    }

    @Test
    fun `model belum ada dan online mengunduh model lalu menerjemahkan`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeClient = FakeMlKitClient(
            modelDownloaded = false,
            translations = mapOf("sup ayam" to "chicken soup")
        )
        val translator = MlKitTranslator(
            mlKitClient = fakeClient,
            connectivityObserver = FakeConnectivityObserver(initialOnline = true),
            dispatcherProvider = testDispatcherProvider(dispatcher)
        )

        val result = translator.toEnglish("sup ayam")

        assertEquals("chicken soup", result.text)
        assertFalse(result.modelUnavailable)
        assertEquals(1, fakeClient.downloadCalls)
        assertEquals(1, fakeClient.translateCalls)
    }

    @Test
    fun `gagal mengunduh model saat online mengembalikan teks asli dan modelUnavailable true`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeClient = FakeMlKitClient(
            modelDownloaded = false,
            downloadResult = AppResult.Error(AppError.Network)
        )
        val translator = MlKitTranslator(
            mlKitClient = fakeClient,
            connectivityObserver = FakeConnectivityObserver(initialOnline = true),
            dispatcherProvider = testDispatcherProvider(dispatcher)
        )

        val result = translator.toIndonesian("Simmer for ten minutes")

        assertEquals("Simmer for ten minutes", result.text)
        assertTrue(result.modelUnavailable)
        assertEquals(1, fakeClient.downloadCalls)
        assertEquals(0, fakeClient.translateCalls)
    }

    @Test
    fun `error saat menerjemahkan ketika model tersedia tidak melempar exception`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeClient = FakeMlKitClient(
            modelDownloaded = true,
            translateError = AppError.Unknown(IllegalStateException("mlkit error"))
        )
        val translator = MlKitTranslator(
            mlKitClient = fakeClient,
            connectivityObserver = FakeConnectivityObserver(initialOnline = true),
            dispatcherProvider = testDispatcherProvider(dispatcher)
        )

        val result = translator.toIndonesian("Chop onions")

        assertEquals("Chop onions", result.text)
        assertFalse(result.modelUnavailable)
    }

    @Test
    fun `permintaan paralel saat model belum ada hanya memicu satu unduhan`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeClient = FakeMlKitClient(
            modelDownloaded = false,
            translations = mapOf(
                "Step 1" to "Langkah 1",
                "Step 2" to "Langkah 2"
            )
        )
        val translator = MlKitTranslator(
            mlKitClient = fakeClient,
            connectivityObserver = FakeConnectivityObserver(initialOnline = true),
            dispatcherProvider = testDispatcherProvider(dispatcher)
        )

        val results = listOf(
            async { translator.toIndonesian("Step 1") },
            async { translator.toIndonesian("Step 2") }
        ).awaitAll()

        assertEquals(listOf("Langkah 1", "Langkah 2"), results.map { it.text })
        assertEquals(1, fakeClient.downloadCalls)
    }

    private class FakeMlKitClient(
        private var modelDownloaded: Boolean,
        private val downloadResult: AppResult<Unit> = AppResult.Success(Unit),
        private val translations: Map<String, String> = emptyMap(),
        private val translateError: AppError? = null
    ) : MlKitClient {
        var downloadCalls = 0
        var translateCalls = 0

        override suspend fun isIndonesianModelDownloaded(): Boolean = modelDownloaded

        override suspend fun downloadModelIfNeeded(
            sourceLanguage: String,
            targetLanguage: String
        ): AppResult<Unit> {
            downloadCalls++
            if (downloadResult is AppResult.Success) {
                modelDownloaded = true
            }
            return downloadResult
        }

        override suspend fun translate(
            text: String,
            sourceLanguage: String,
            targetLanguage: String
        ): AppResult<String> {
            translateCalls++
            if (translateError != null) {
                return AppResult.Error(translateError)
            }
            return AppResult.Success(translations[text] ?: text)
        }
    }

    private class FakeConnectivityObserver(initialOnline: Boolean) : ConnectivityObserver {
        private val state = MutableStateFlow(initialOnline)
        override val isOnline: Flow<Boolean> = state
    }

    private fun testDispatcherProvider(dispatcher: CoroutineDispatcher): DispatcherProvider =
        object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        }
}
