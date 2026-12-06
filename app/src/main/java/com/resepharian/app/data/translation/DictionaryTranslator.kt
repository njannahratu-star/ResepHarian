package com.resepharian.app.data.translation

import android.content.Context
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.NameNormalizer
import com.resepharian.app.domain.TranslationResult
import com.resepharian.app.domain.Translator
import com.squareup.moshi.JsonReader
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.Buffer
import java.io.InputStream
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Kontrak pencarian kamus lokal bahan dan satuan (BR-07, BR-26).
 */
interface DictionaryLookup {
    suspend fun lookupEnglish(text: String): String?
    suspend fun lookupIndonesian(text: String): String?
}

/**
 * Penerjemah berbasis kamus lokal JSON di assets untuk bahan makanan dan satuan takaran.
 */
@Singleton
class DictionaryTranslator internal constructor(
    private val openAsset: (String) -> InputStream,
    private val dispatcherProvider: DispatcherProvider
) : DictionaryLookup, Translator {

    @Inject
    constructor(
        @ApplicationContext context: Context,
        dispatcherProvider: DispatcherProvider
    ) : this(
        openAsset = { fileName -> context.assets.open(fileName) },
        dispatcherProvider = dispatcherProvider
    )

    private val loadMutex = Mutex()

    @Volatile
    private var cachedMaps: DictionaryMaps? = null

    override suspend fun toEnglish(text: String): TranslationResult =
        TranslationResult(text = lookupEnglish(text) ?: text)

    override suspend fun toIndonesian(text: String): TranslationResult =
        TranslationResult(text = lookupIndonesian(text) ?: text)

    override suspend fun lookupIndonesian(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null

        val maps = ensureLoaded()

        val normalizedIngredient = NameNormalizer.normalize(trimmed)
        if (normalizedIngredient.isNotEmpty()) {
            maps.ingredientsEnToId[normalizedIngredient]?.let { translated ->
                return applyCapitalization(translated = translated, original = trimmed)
            }
        }

        val unitKey = normalizeUnitKey(trimmed)
        if (unitKey.isNotEmpty()) {
            maps.unitsEnToId[unitKey]?.let { translated ->
                return applyCapitalization(translated = translated, original = trimmed)
            }
        }

        val amountUnitMatch = AMOUNT_UNIT_REGEX.matchEntire(trimmed)
        if (amountUnitMatch != null) {
            val amountPart = amountUnitMatch.groupValues[1]
            val unitPart = normalizeUnitKey(amountUnitMatch.groupValues[2])
            maps.unitsEnToId[unitPart]?.let { translatedUnit ->
                return "$amountPart $translatedUnit"
            }
        }

        return null
    }

    override suspend fun lookupEnglish(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null

        val maps = ensureLoaded()
        val normalizedId = normalizeIndonesian(trimmed)
        if (normalizedId.isNotEmpty()) {
            maps.ingredientsIdToEn[normalizedId]?.let { translated ->
                return applyCapitalization(translated = translated, original = trimmed)
            }
            maps.unitsIdToEn[normalizedId]?.let { translated ->
                return applyCapitalization(translated = translated, original = trimmed)
            }
        }

        val amountUnitMatch = AMOUNT_UNIT_REGEX.matchEntire(trimmed)
        if (amountUnitMatch != null) {
            val amountPart = amountUnitMatch.groupValues[1]
            val unitPart = normalizeIndonesian(amountUnitMatch.groupValues[2])
            maps.unitsIdToEn[unitPart]?.let { translatedUnit ->
                return "$amountPart $translatedUnit"
            }
        }

        return null
    }

    private suspend fun ensureLoaded(): DictionaryMaps {
        cachedMaps?.let { return it }
        return loadMutex.withLock {
            cachedMaps?.let { return@withLock it }
            withContext(dispatcherProvider.io) {
                val ingredientsEnToId = loadDictionarySafely(INGREDIENTS_ASSET)
                val unitsEnToId = loadDictionarySafely(UNITS_ASSET)
                val maps = DictionaryMaps(
                    ingredientsEnToId = ingredientsEnToId,
                    unitsEnToId = unitsEnToId,
                    ingredientsIdToEn = buildReverseDictionary(ingredientsEnToId),
                    unitsIdToEn = buildReverseDictionary(unitsEnToId)
                )
                cachedMaps = maps
                maps
            }
        }
    }

    private fun loadDictionarySafely(assetFileName: String): Map<String, String> = try {
        openAsset(assetFileName).use { inputStream ->
            parseJsonDictionary(inputStream)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        emptyMap()
    }

    private fun parseJsonDictionary(inputStream: InputStream): Map<String, String> {
        val buffer = Buffer().readFrom(inputStream)
        val result = linkedMapOf<String, String>()
        JsonReader.of(buffer).use { reader ->
            reader.beginObject()
            while (reader.hasNext()) {
                val key = reader.nextName().trim()
                val value = reader.nextString().trim()
                if (key.isNotEmpty() && value.isNotEmpty()) {
                    result.putIfAbsent(key, value)
                }
            }
            reader.endObject()
        }
        return result
    }

    private fun buildReverseDictionary(enToId: Map<String, String>): Map<String, String> {
        val idToEn = linkedMapOf<String, String>()
        for ((en, id) in enToId) {
            val normalizedId = normalizeIndonesian(id)
            if (normalizedId.isNotEmpty()) {
                idToEn.putIfAbsent(normalizedId, en)
            }
        }
        return idToEn
    }

    private fun normalizeUnitKey(text: String): String {
        val normalized = text.trim()
            .lowercase(Locale.ROOT)
            .replace(MULTI_SPACE_REGEX, " ")
        return normalized.trimEnd('.').trim()
    }

    private fun normalizeIndonesian(text: String): String =
        text.trim()
            .lowercase(Locale.ROOT)
            .replace(MULTI_SPACE_REGEX, " ")

    private fun applyCapitalization(translated: String, original: String): String {
        val firstChar = original.firstOrNull() ?: return translated
        return if (firstChar.isUpperCase()) {
            translated.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
            }
        } else {
            translated
        }
    }

    private data class DictionaryMaps(
        val ingredientsEnToId: Map<String, String>,
        val unitsEnToId: Map<String, String>,
        val ingredientsIdToEn: Map<String, String>,
        val unitsIdToEn: Map<String, String>
    )

    companion object {
        internal const val INGREDIENTS_ASSET = "dictionary_ingredients_id.json"
        internal const val UNITS_ASSET = "dictionary_units_id.json"
        private val MULTI_SPACE_REGEX = Regex("""\s+""")
        private val AMOUNT_UNIT_REGEX = Regex("""^(\d+\s+\d+\s*/\s*\d+|\d+\s*/\s*\d+|\d+(?:\.\d+)?)\s+(.+)$""")
    }
}
