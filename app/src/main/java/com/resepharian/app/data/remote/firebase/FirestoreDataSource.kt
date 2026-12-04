package com.resepharian.app.data.remote.firebase

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executor
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Payload dokumen favorit yang ditulis ke `users/{uid}/favorites/{recipeKey}`.
 */
data class FavoriteRemotePayload(
    val recipeKey: String,
    val createdAt: Long,
    val isDeleted: Boolean,
    val title: String?,
    val thumbUrl: String?
)

/**
 * Payload item bahan yang tertanam di dalam dokumen resep pengguna pada Firestore.
 */
data class RecipeIngredientRemotePayload(
    val position: Int,
    val name: String,
    val nameKey: String,
    val measure: String
)

/**
 * Payload dokumen resep pengguna yang ditulis ke `users/{uid}/recipes/{recipeKey}`.
 */
data class RecipeRemotePayload(
    val recipeKey: String,
    val source: String,
    val ownerUid: String,
    val title: String,
    val originalLang: String,
    val category: String?,
    val area: String?,
    val tags: List<String>,
    val instructions: List<String>,
    val thumbUrl: String?,
    val youtubeUrl: String?,
    val sourceUrl: String?,
    val ingredients: List<RecipeIngredientRemotePayload>,
    val isDeleted: Boolean
)

/**
 * Payload dokumen resep daftar belanja yang ditulis ke `users/{uid}/shoppingRecipes/{id}`.
 */
data class ShoppingRecipeRemotePayload(
    val id: String,
    val recipeKey: String,
    val multiplier: Double,
    val addedAt: Long,
    val isDeleted: Boolean
)

/**
 * Payload sumber takaran yang tertanam pada array `sources[]` di `shoppingItems/{id}`.
 */
data class ShoppingItemSourceRemotePayload(
    val id: String,
    val shoppingRecipeId: String?,
    val measureText: String,
    val addedAt: Long
)

/**
 * Payload dokumen item daftar belanja yang ditulis ke `users/{uid}/shoppingItems/{id}`.
 */
data class ShoppingItemRemotePayload(
    val id: String,
    val nameKey: String,
    val displayName: String,
    val isChecked: Boolean,
    val createdAt: Long,
    val sources: List<ShoppingItemSourceRemotePayload>,
    val isDeleted: Boolean
)

/**
 * Kontrak sumber data jarak jauh Cloud Firestore untuk mendorong perubahan lokal pengguna.
 */
interface FirestoreDataSource {

    suspend fun pushFavorite(uid: String, payload: FavoriteRemotePayload): Long

    suspend fun pushRecipe(uid: String, payload: RecipeRemotePayload): Long

    suspend fun pushShoppingRecipe(uid: String, payload: ShoppingRecipeRemotePayload): Long

    suspend fun pushShoppingItem(uid: String, payload: ShoppingItemRemotePayload): Long
}

/**
 * Implementasi [FirestoreDataSource] menggunakan [FirebaseFirestore] dengan `serverTimestamp()`
 * dan pembacaan ulang dari server untuk mendapatkan nilai `updatedAt` final.
 */
class FirebaseFirestoreDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) : FirestoreDataSource {

    override suspend fun pushFavorite(uid: String, payload: FavoriteRemotePayload): Long {
        val docRef = userDocument(uid)
            .collection(COLLECTION_FAVORITES)
            .document(requireNonBlank(payload.recipeKey, "recipeKey"))
        val data = mapOf<String, Any?>(
            FIELD_CREATED_AT to payload.createdAt,
            FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
            FIELD_IS_DELETED to payload.isDeleted,
            FIELD_TITLE to payload.title,
            FIELD_THUMB_URL to payload.thumbUrl
        )
        return writeAndReadServerTimestamp(docRef, data)
    }

    override suspend fun pushRecipe(uid: String, payload: RecipeRemotePayload): Long {
        val docRef = userDocument(uid)
            .collection(COLLECTION_RECIPES)
            .document(requireNonBlank(payload.recipeKey, "recipeKey"))
        val ingredientsData = payload.ingredients.map { ingredient ->
            mapOf<String, Any>(
                FIELD_POSITION to ingredient.position,
                FIELD_NAME to ingredient.name,
                FIELD_NAME_KEY to ingredient.nameKey,
                FIELD_MEASURE to ingredient.measure
            )
        }
        val data = mapOf<String, Any?>(
            FIELD_RECIPE_KEY to payload.recipeKey,
            FIELD_SOURCE to payload.source,
            FIELD_OWNER_UID to payload.ownerUid,
            FIELD_TITLE to payload.title,
            FIELD_ORIGINAL_LANG to payload.originalLang,
            FIELD_CATEGORY to payload.category,
            FIELD_AREA to payload.area,
            FIELD_TAGS to payload.tags,
            FIELD_INSTRUCTIONS to payload.instructions,
            FIELD_THUMB_URL to payload.thumbUrl,
            FIELD_YOUTUBE_URL to payload.youtubeUrl,
            FIELD_SOURCE_URL to payload.sourceUrl,
            FIELD_INGREDIENTS to ingredientsData,
            FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
            FIELD_IS_DELETED to payload.isDeleted
        )
        return writeAndReadServerTimestamp(docRef, data)
    }

    override suspend fun pushShoppingRecipe(
        uid: String,
        payload: ShoppingRecipeRemotePayload
    ): Long {
        val docRef = userDocument(uid)
            .collection(COLLECTION_SHOPPING_RECIPES)
            .document(requireNonBlank(payload.id, "id"))
        val data = mapOf<String, Any?>(
            FIELD_ID to payload.id,
            FIELD_RECIPE_KEY to payload.recipeKey,
            FIELD_MULTIPLIER to payload.multiplier,
            FIELD_ADDED_AT to payload.addedAt,
            FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
            FIELD_IS_DELETED to payload.isDeleted
        )
        return writeAndReadServerTimestamp(docRef, data)
    }

    override suspend fun pushShoppingItem(uid: String, payload: ShoppingItemRemotePayload): Long {
        val docRef = userDocument(uid)
            .collection(COLLECTION_SHOPPING_ITEMS)
            .document(requireNonBlank(payload.id, "id"))
        val sourcesData = payload.sources.map { source ->
            mapOf<String, Any?>(
                FIELD_ID to source.id,
                FIELD_SHOPPING_RECIPE_ID to source.shoppingRecipeId,
                FIELD_MEASURE_TEXT to source.measureText,
                FIELD_ADDED_AT to source.addedAt
            )
        }
        val data = mapOf<String, Any?>(
            FIELD_ID to payload.id,
            FIELD_NAME_KEY to payload.nameKey,
            FIELD_DISPLAY_NAME to payload.displayName,
            FIELD_IS_CHECKED to payload.isChecked,
            FIELD_CREATED_AT to payload.createdAt,
            FIELD_SOURCES to sourcesData,
            FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
            FIELD_IS_DELETED to payload.isDeleted
        )
        return writeAndReadServerTimestamp(docRef, data)
    }

    private fun userDocument(uid: String): DocumentReference =
        firestore.collection(COLLECTION_USERS)
            .document(requireNonBlank(uid, "uid"))

    private suspend fun writeAndReadServerTimestamp(
        docRef: DocumentReference,
        data: Map<String, Any?>
    ): Long {
        docRef.set(data).awaitUnit()
        val snapshot = docRef.get(Source.SERVER).awaitResult()
        return snapshot.getTimestamp(FIELD_UPDATED_AT)?.toDate()?.time
            ?: snapshot.getLong(FIELD_UPDATED_AT)
            ?: throw IllegalStateException("Field updatedAt server tidak tersedia setelah penulisan")
    }

    private fun requireNonBlank(value: String, fieldName: String): String {
        val clean = value.trim()
        require(clean.isNotEmpty()) { "$fieldName tidak boleh kosong untuk operasi Firestore" }
        return clean
    }

    private companion object {
        const val COLLECTION_USERS = "users"
        const val COLLECTION_FAVORITES = "favorites"
        const val COLLECTION_RECIPES = "recipes"
        const val COLLECTION_SHOPPING_RECIPES = "shoppingRecipes"
        const val COLLECTION_SHOPPING_ITEMS = "shoppingItems"

        const val FIELD_ID = "id"
        const val FIELD_RECIPE_KEY = "recipeKey"
        const val FIELD_SOURCE = "source"
        const val FIELD_OWNER_UID = "ownerUid"
        const val FIELD_TITLE = "title"
        const val FIELD_ORIGINAL_LANG = "originalLang"
        const val FIELD_CATEGORY = "category"
        const val FIELD_AREA = "area"
        const val FIELD_TAGS = "tags"
        const val FIELD_INSTRUCTIONS = "instructions"
        const val FIELD_THUMB_URL = "thumbUrl"
        const val FIELD_YOUTUBE_URL = "youtubeUrl"
        const val FIELD_SOURCE_URL = "sourceUrl"
        const val FIELD_INGREDIENTS = "ingredients"
        const val FIELD_POSITION = "position"
        const val FIELD_NAME = "name"
        const val FIELD_NAME_KEY = "nameKey"
        const val FIELD_MEASURE = "measure"
        const val FIELD_DISPLAY_NAME = "displayName"
        const val FIELD_IS_CHECKED = "isChecked"
        const val FIELD_SOURCES = "sources"
        const val FIELD_SHOPPING_RECIPE_ID = "shoppingRecipeId"
        const val FIELD_MEASURE_TEXT = "measureText"
        const val FIELD_MULTIPLIER = "multiplier"
        const val FIELD_CREATED_AT = "createdAt"
        const val FIELD_ADDED_AT = "addedAt"
        const val FIELD_UPDATED_AT = "updatedAt"
        const val FIELD_IS_DELETED = "isDeleted"
    }
}

private val firestoreTaskExecutor = Executor { runnable -> runnable.run() }

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener(firestoreTaskExecutor) { task ->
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
    addOnCompleteListener(firestoreTaskExecutor) { task ->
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
