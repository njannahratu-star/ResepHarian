package com.resepharian.app.data.remote.mealdb

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.di.NetworkModule
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

class MealDbApiTest {

    private lateinit var server: MockWebServer
    private lateinit var api: MealDbApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = createApi(timeoutMillis = 5_000L)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `respons normal searchMeals ter-parse dengan benar`() = runTest {
        val body = """
            {
              "meals": [
                {
                  "idMeal": "52771",
                  "strMeal": "Spicy Arrabiata Penne",
                  "strCategory": "Vegetarian",
                  "strArea": "Italian",
                  "strInstructions": "Cook pasta.",
                  "strMealThumb": "https://example.com/thumb.jpg",
                  "strTags": "Pasta,Curry",
                  "strYoutube": "https://youtube.com/watch?v=1",
                  "strSource": "https://example.com/recipe",
                  "strIngredient1": "penne rigate",
                  "strIngredient2": "olive oil",
                  "strMeasure1": "1 pound",
                  "strMeasure2": "1/4 cup"
                }
              ]
            }
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(body))

        val response = api.searchMeals("Arrabiata")
        val recorded = server.takeRequest()

        assertEquals("/search.php?s=Arrabiata", recorded.path)
        assertEquals(1, response.meals?.size)
        val meal = response.meals?.first()
        assertEquals("52771", meal?.idMeal)
        assertEquals("Spicy Arrabiata Penne", meal?.strMeal)
        assertEquals("Vegetarian", meal?.strCategory)
        assertEquals("Italian", meal?.strArea)
        assertEquals("penne rigate", meal?.strIngredient1)
        assertEquals("1 pound", meal?.strMeasure1)
        assertNull(meal?.strIngredient3)
    }

    @Test
    fun `respons dengan meals null menghasilkan meals null bukan exception`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"meals": null}"""))

        val response = api.searchMeals("tidak_ada")

        assertNull(response.meals)
    }

    @Test
    fun `field tak dikenal di JSON diabaikan oleh Moshi`() = runTest {
        val body = """
            {
              "unexpectedRootField": 123,
              "meals": [
                {
                  "idMeal": "52772",
                  "strMeal": "Teriyaki Chicken",
                  "extraNested": {"foo": "bar"},
                  "extraArray": [1, 2, 3]
                }
              ]
            }
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(body))

        val response = api.lookupMealById("52772")

        assertEquals("52772", response.meals?.firstOrNull()?.idMeal)
        assertEquals("Teriyaki Chicken", response.meals?.firstOrNull()?.strMeal)
    }

    @Test
    fun `timeout permintaan menghasilkan AppError Timeout`() = runTest {
        val shortTimeoutApi = createApi(timeoutMillis = 200L)
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"meals": []}""")
                .setBodyDelay(1_000L, TimeUnit.MILLISECONDS)
        )

        val result = runCatching { shortTimeoutApi.getRandomMeal() }
        val error = result.exceptionOrNull()?.toAppError()

        assertTrue(result.isFailure)
        assertEquals(AppError.Timeout, error)
    }

    @Test
    fun `pemetaan exception IOException dan HTTP 5xx sesuai kontrak AppError`() {
        val networkError = IOException("no internet").toAppError()
        val http503 = HttpException(
            Response.error<String>(503, "Service Unavailable".toResponseBody("text/plain".toMediaType()))
        ).toAppError()
        val http404 = HttpException(
            Response.error<String>(404, "Not Found".toResponseBody("text/plain".toMediaType()))
        ).toAppError()

        assertEquals(AppError.Network, networkError)
        assertEquals(AppError.Server(503), http503)
        assertEquals(AppError.NotFound, http404)
    }

    @Test
    fun `endpoint kategori area dan filter ter-parse dengan benar`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"categories":[{"idCategory":"1","strCategory":"Beef","strCategoryThumb":"https://example.com/beef.png"}]}"""
            )
        )
        server.enqueue(
            MockResponse().setBody("""{"meals":[{"strArea":"Indonesian"}]}""")
        )
        server.enqueue(
            MockResponse().setBody(
                """{"meals":[{"idMeal":"52874","strMeal":"Beef Pie","strMealThumb":"https://example.com/pie.jpg"}]}"""
            )
        )

        val categories = api.getCategories()
        val areas = api.getAreas()
        val filtered = api.filterByCategory("Beef")

        assertEquals("/categories.php", server.takeRequest().path)
        assertEquals("/list.php?a=list", server.takeRequest().path)
        assertEquals("/filter.php?c=Beef", server.takeRequest().path)
        assertEquals("Beef", categories.categories?.firstOrNull()?.strCategory)
        assertEquals("Indonesian", areas.meals?.firstOrNull()?.strArea)
        assertEquals("52874", filtered.meals?.firstOrNull()?.idMeal)
    }

    private fun createApi(timeoutMillis: Long): MealDbApi {
        val moshi = NetworkModule.createMoshi()
        val client = NetworkModule.createOkHttpClient(
            isDebug = false,
            timeoutMillis = timeoutMillis,
            httpsOnly = false
        )
        return NetworkModule.createRetrofit(
            baseUrl = server.url("/").toString(),
            okHttpClient = client,
            moshi = moshi
        ).create(MealDbApi::class.java)
    }
}
