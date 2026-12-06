package com.resepharian.app.data.translation

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.domain.TranslationResult
import com.resepharian.app.domain.Translator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import com.google.mlkit.nl.translate.Translator as MlKitSdkTranslator

/**
 * Kontrak penerjemah mesin (ML Kit) yang dapat gagal sehingga dibungkus [AppResult].
 */
interface MachineTranslator {
    suspend fun translateToEnglish(text: String): AppResult<String>
    suspend fun translateToIndonesian(text: String): AppResult<String>
}

/**
 * Abstraksi tipis di atas klien ML Kit Translate untuk memudahkan pengujian unit.
 */
internal interface MlKitClient {
    suspend fun isIndonesianModelDownloaded(): Boolean
    suspend fun downloadModelIfNeeded(sourceLanguage: String, targetLanguage: String): AppResult<Unit>
    suspend fun translate(text: String, sourceLanguage: String, targetLanguage: String): AppResult<String>
}

/**
 * Penerjemah on-device berbasis ML Kit Translate untuk pasangan bahasa Inggris ↔ Indonesia.
 * Model diunduh saat pertama kali dibutuhkan; jika belum tersedia dan offline, mengembalikan
 * teks asli dengan `modelUnavailable = true` tanpa melempar exception (BR-25).
 */
@Singleton
class MlKitTranslator internal constructor(
    private val mlKitClient: MlKitClient,
    private val connectivityObserver: ConnectivityObserver,
    private val dispatcherProvider: DispatcherProvider
) : MachineTranslator, Translator {

    @Inject
    constructor(
        connectivityObserver: ConnectivityObserver,
        dispatcherProvider: DispatcherProvider
    ) : this(
        mlKitClient = DefaultMlKitClient(),
        connectivityObserver = connectivityObserver,
        dispatcherProvider = dispatcherProvider
    )

    private val downloadMutex = Mutex()

    override suspend fun toEnglish(text: String): TranslationResult =
        toTranslationResult(originalText = text, result = translateToEnglish(text))

    override suspend fun toIndonesian(text: String): TranslationResult =
        toTranslationResult(originalText = text, result = translateToIndonesian(text))

    override suspend fun translateToEnglish(text: String): AppResult<String> =
        translateDirection(
            text = text,
            sourceLanguage = TranslateLanguage.INDONESIAN,
            targetLanguage = TranslateLanguage.ENGLISH
        )

    override suspend fun translateToIndonesian(text: String): AppResult<String> =
        translateDirection(
            text = text,
            sourceLanguage = TranslateLanguage.ENGLISH,
            targetLanguage = TranslateLanguage.INDONESIAN
        )

    private suspend fun translateDirection(
        text: String,
        sourceLanguage: String,
        targetLanguage: String
    ): AppResult<String> {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            return AppResult.Success(text)
        }

        return withContext(dispatcherProvider.io) {
            val ensureResult = ensureModelReady(
                sourceLanguage = sourceLanguage,
                targetLanguage = targetLanguage
            )
            if (ensureResult is AppResult.Error) {
                return@withContext ensureResult
            }

            when (val translated = mlKitClient.translate(cleanText, sourceLanguage, targetLanguage)) {
                is AppResult.Success -> translated
                is AppResult.Error -> {
                    val stillDownloaded = mlKitClient.isIndonesianModelDownloaded()
                    if (!stillDownloaded) {
                        AppResult.Error(AppError.Network)
                    } else {
                        translated
                    }
                }
            }
        }
    }

    private suspend fun ensureModelReady(
        sourceLanguage: String,
        targetLanguage: String
    ): AppResult<Unit> = downloadMutex.withLock {
        if (mlKitClient.isIndonesianModelDownloaded()) {
            return@withLock AppResult.Success(Unit)
        }

        val online = isOnlineSafely()
        if (!online) {
            return@withLock AppResult.Error(AppError.Network)
        }

        mlKitClient.downloadModelIfNeeded(
            sourceLanguage = sourceLanguage,
            targetLanguage = targetLanguage
        )
    }

    private suspend fun isOnlineSafely(): Boolean = try {
        connectivityObserver.isOnline.first()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }

    private fun toTranslationResult(
        originalText: String,
        result: AppResult<String>
    ): TranslationResult = when (result) {
        is AppResult.Success -> TranslationResult(text = result.data, modelUnavailable = false)
        is AppResult.Error -> TranslationResult(
            text = originalText,
            modelUnavailable = result.error is AppError.Network
        )
    }
}

private class DefaultMlKitClient : MlKitClient {

    private val modelManager: RemoteModelManager by lazy { RemoteModelManager.getInstance() }
    private val indonesianModel: TranslateRemoteModel by lazy {
        TranslateRemoteModel.Builder(TranslateLanguage.INDONESIAN).build()
    }
    private val downloadConditions: DownloadConditions by lazy {
        DownloadConditions.Builder().build()
    }
    private val enToIdTranslator: MlKitSdkTranslator by lazy {
        Translation.getClient(
            TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(TranslateLanguage.INDONESIAN)
                .build()
        )
    }
    private val idToEnTranslator: MlKitSdkTranslator by lazy {
        Translation.getClient(
            TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.INDONESIAN)
                .setTargetLanguage(TranslateLanguage.ENGLISH)
                .build()
        )
    }

    override suspend fun isIndonesianModelDownloaded(): Boolean = try {
        modelManager.isModelDownloaded(indonesianModel).awaitResult()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }

    override suspend fun downloadModelIfNeeded(
        sourceLanguage: String,
        targetLanguage: String
    ): AppResult<Unit> = try {
        clientFor(sourceLanguage, targetLanguage)
            .downloadModelIfNeeded(downloadConditions)
            .awaitUnit()
        AppResult.Success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        AppResult.Error(AppError.Network)
    }

    override suspend fun translate(
        text: String,
        sourceLanguage: String,
        targetLanguage: String
    ): AppResult<String> = try {
        val translated = clientFor(sourceLanguage, targetLanguage)
            .translate(text)
            .awaitResult()
        AppResult.Success(translated)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        AppResult.Error(AppError.Unknown(e))
    }

    private fun clientFor(sourceLanguage: String, targetLanguage: String): MlKitSdkTranslator =
        if (sourceLanguage == TranslateLanguage.ENGLISH && targetLanguage == TranslateLanguage.INDONESIAN) {
            enToIdTranslator
        } else {
            idToEnTranslator
        }
}

private val directTaskExecutor = Executor { runnable -> runnable.run() }

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener(directTaskExecutor) { task ->
        if (task.isCanceled) {
            continuation.cancel()
        } else {
            val exception = task.exception
            if (exception != null) {
                continuation.resumeWithException(exception)
            } else {
                continuation.resume(task.result)
            }
        }
    }
}

private suspend fun Task<Void>.awaitUnit() = suspendCancellableCoroutine<Unit> { continuation ->
    addOnCompleteListener(directTaskExecutor) { task ->
        if (task.isCanceled) {
            continuation.cancel()
        } else {
            val exception = task.exception
            if (exception != null) {
                continuation.resumeWithException(exception)
            } else {
                continuation.resume(Unit)
            }
        }
    }
}
