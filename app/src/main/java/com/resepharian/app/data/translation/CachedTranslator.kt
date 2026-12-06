package com.resepharian.app.data.translation

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.data.local.dao.TranslationCacheDao
import com.resepharian.app.data.local.entity.TranslationCacheEntity
import com.resepharian.app.domain.TranslationResult
import com.resepharian.app.domain.Translator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Penerjemah utama dengan urutan: cache lokal (`translation_cache`) → kamus lokal → ML Kit →
 * teks asli jika gagal (BR-07, BR-24, BR-25, BR-26).
 */
@Singleton
class CachedTranslator internal constructor(
    private val dictionaryLookup: DictionaryLookup,
    private val machineTranslator: MachineTranslator,
    private val translationCacheDao: TranslationCacheDao,
    private val dispatcherProvider: DispatcherProvider,
    private val nowMillisProvider: () -> Long = System::currentTimeMillis
) : Translator {

    @Inject
    constructor(
        dictionaryTranslator: DictionaryTranslator,
        mlKitTranslator: MlKitTranslator,
        translationCacheDao: TranslationCacheDao,
        dispatcherProvider: DispatcherProvider
    ) : this(
        dictionaryLookup = dictionaryTranslator,
        machineTranslator = mlKitTranslator,
        translationCacheDao = translationCacheDao,
        dispatcherProvider = dispatcherProvider
    )

    override suspend fun toEnglish(text: String): TranslationResult = translate(
        text = text,
        languagePair = PAIR_ID_TO_EN,
        lookupDictionary = { dictionaryLookup.lookupEnglish(it) },
        translateWithMachine = { machineTranslator.translateToEnglish(it) }
    )

    override suspend fun toIndonesian(text: String): TranslationResult = translate(
        text = text,
        languagePair = PAIR_EN_TO_ID,
        lookupDictionary = { dictionaryLookup.lookupIndonesian(it) },
        translateWithMachine = { machineTranslator.translateToIndonesian(it) }
    )

    private suspend fun translate(
        text: String,
        languagePair: String,
        lookupDictionary: suspend (String) -> String?,
        translateWithMachine: suspend (String) -> AppResult<String>
    ): TranslationResult {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            return TranslationResult(text = text)
        }

        val cacheKey = computeCacheKey(languagePair = languagePair, text = cleanText)

        getCachedOrNull(cacheKey)?.let { cached ->
            return TranslationResult(text = cached.translatedText)
        }

        lookupDictionary(cleanText)?.let { dictionaryMatch ->
            saveToCache(
                cacheKey = cacheKey,
                sourceText = cleanText,
                translatedText = dictionaryMatch
            )
            return TranslationResult(text = dictionaryMatch)
        }

        return when (val machineResult = translateWithMachine(cleanText)) {
            is AppResult.Success -> {
                val translated = machineResult.data
                saveToCache(
                    cacheKey = cacheKey,
                    sourceText = cleanText,
                    translatedText = translated
                )
                TranslationResult(text = translated)
            }

            is AppResult.Error -> TranslationResult(
                text = cleanText,
                modelUnavailable = machineResult.error is AppError.Network
            )
        }
    }

    private suspend fun getCachedOrNull(cacheKey: String): TranslationCacheEntity? =
        withContext(dispatcherProvider.io) {
            try {
                translationCacheDao.getByKey(cacheKey)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }

    private suspend fun saveToCache(
        cacheKey: String,
        sourceText: String,
        translatedText: String
    ) {
        withContext(dispatcherProvider.io) {
            try {
                translationCacheDao.upsert(
                    TranslationCacheEntity(
                        key = cacheKey,
                        sourceText = sourceText,
                        translatedText = translatedText,
                        createdAt = nowMillisProvider()
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Kegagalan penulisan cache tidak boleh menggagalkan hasil terjemahan.
            }
        }
    }

    companion object {
        internal const val PAIR_EN_TO_ID = "en-id"
        internal const val PAIR_ID_TO_EN = "id-en"

        /**
         * Menghitung kunci cache SHA-256 dari `pasangan_bahasa + teks`.
         */
        internal fun computeCacheKey(languagePair: String, text: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest("$languagePair$text".toByteArray(Charsets.UTF_8))
            return bytes.joinToString(separator = "") { byte -> "%02x".format(byte) }
        }
    }
}
