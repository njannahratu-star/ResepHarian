package com.resepharian.app.navigation

import android.net.Uri

/**
 * Definisi konstanta rute string dan pembentuk rute argumen untuk seluruh layar S01-S14.
 */
object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    const val HOME = "home"

    const val ARG_QUERY = "query"
    const val ARG_CATEGORY = "category"
    const val ARG_AREA = "area"
    const val ARG_RECIPE_KEY = "recipeKey"

    const val SEARCH_RESULT =
        "search_result?$ARG_QUERY={$ARG_QUERY}&$ARG_CATEGORY={$ARG_CATEGORY}&$ARG_AREA={$ARG_AREA}"
    const val DETAIL = "detail/{$ARG_RECIPE_KEY}"
    const val COOK_MODE = "cook_mode?$ARG_RECIPE_KEY={$ARG_RECIPE_KEY}"
    const val FAVORITE = "favorite"
    const val SHOPPING = "shopping"
    const val MY_RECIPES = "my_recipes"
    const val RECIPE_FORM = "recipe_form?$ARG_RECIPE_KEY={$ARG_RECIPE_KEY}"
    const val PROFILE = "profile"
    const val ABOUT = "about"

    fun searchResult(
        query: String? = null,
        category: String? = null,
        area: String? = null
    ): String {
        val params = buildList {
            if (!query.isNullOrBlank()) add("$ARG_QUERY=${Uri.encode(query)}")
            if (!category.isNullOrBlank()) add("$ARG_CATEGORY=${Uri.encode(category)}")
            if (!area.isNullOrBlank()) add("$ARG_AREA=${Uri.encode(area)}")
        }
        return if (params.isEmpty()) "search_result" else "search_result?${params.joinToString("&")}"
    }

    fun detail(recipeKey: String): String = "detail/${Uri.encode(recipeKey)}"

    fun cookMode(recipeKey: String? = null): String =
        if (recipeKey.isNullOrBlank()) "cook_mode" else "cook_mode?$ARG_RECIPE_KEY=${Uri.encode(recipeKey)}"

    fun recipeForm(recipeKey: String? = null): String =
        if (recipeKey.isNullOrBlank()) "recipe_form" else "recipe_form?$ARG_RECIPE_KEY=${Uri.encode(recipeKey)}"
}
