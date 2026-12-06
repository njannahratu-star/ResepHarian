package com.resepharian.app.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.resepharian.app.R
import com.resepharian.app.feature.auth.ForgotPasswordScreen
import com.resepharian.app.feature.auth.LoginScreen
import com.resepharian.app.feature.auth.RegisterScreen
import com.resepharian.app.feature.auth.SplashScreen
import com.resepharian.app.feature.detail.CookModeScreen
import com.resepharian.app.feature.detail.DetailScreen
import com.resepharian.app.feature.favorite.FavoriteScreen
import com.resepharian.app.feature.home.HomeScreen
import com.resepharian.app.feature.myrecipe.MyRecipesScreen
import com.resepharian.app.feature.myrecipe.RecipeFormScreen
import com.resepharian.app.feature.search.SearchResultScreen
import com.resepharian.app.feature.settings.AboutScreen
import com.resepharian.app.feature.settings.ProfileScreen
import com.resepharian.app.feature.shopping.ShoppingScreen

private data class BottomNavTab(
    val route: String,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int
)

private val bottomNavTabs = listOf(
    BottomNavTab(
        route = Routes.HOME,
        labelRes = R.string.nav_home,
        iconRes = R.drawable.ic_nav_home
    ),
    BottomNavTab(
        route = Routes.FAVORITE,
        labelRes = R.string.nav_favorite,
        iconRes = R.drawable.ic_nav_favorite
    ),
    BottomNavTab(
        route = Routes.SHOPPING,
        labelRes = R.string.nav_shopping,
        iconRes = R.drawable.ic_nav_shopping
    ),
    BottomNavTab(
        route = Routes.MY_RECIPES,
        labelRes = R.string.nav_my_recipes,
        iconRes = R.drawable.ic_nav_my_recipes
    ),
    BottomNavTab(
        route = Routes.PROFILE,
        labelRes = R.string.nav_profile,
        iconRes = R.drawable.ic_nav_profile
    )
)

private val bottomNavRoutes = bottomNavTabs.map { it.route }.toSet()

/**
 * Grafik navigasi utama aplikasi yang menghubungkan seluruh layar S01-S14 beserta bottom navigation.
 */
@Composable
fun AppNavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = currentDestination?.route in bottomNavRoutes

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == tab.route
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navController.navigateToBottomTab(tab.route) },
                            icon = {
                                Icon(
                                    painter = painterResource(id = tab.iconRes),
                                    contentDescription = stringResource(id = tab.labelRes)
                                )
                            },
                            label = { Text(text = stringResource(id = tab.labelRes)) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(route = Routes.SPLASH) {
                SplashScreen(
                    onNavigateToHome = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToLogin = {
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(route = Routes.LOGIN) {
                LoginScreen(
                    onLoginSuccess = {
                        navController.navigateToHomeClearingLogin()
                    },
                    onNavigateToRegister = {
                        navController.navigate(Routes.REGISTER) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToForgotPassword = {
                        navController.navigate(Routes.FORGOT_PASSWORD) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(route = Routes.REGISTER) {
                RegisterScreen(
                    onRegisterSuccess = {
                        navController.navigateToHomeClearingLogin()
                    },
                    onNavigateBackToLogin = {
                        navController.popBackStack()
                    }
                )
            }
            composable(route = Routes.FORGOT_PASSWORD) {
                ForgotPasswordScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }
            composable(route = Routes.HOME) {
                HomeScreen(
                    onNavigateToSearch = { query ->
                        navController.navigate(Routes.searchResult(query = query))
                    },
                    onNavigateToCategory = { category ->
                        navController.navigate(Routes.searchResult(category = category))
                    },
                    onNavigateToArea = { area ->
                        navController.navigate(Routes.searchResult(area = area))
                    },
                    onNavigateToDetail = { recipeKey ->
                        navController.navigate(Routes.detail(recipeKey))
                    }
                )
            }
            composable(
                route = Routes.SEARCH_RESULT,
                arguments = listOf(
                    navArgument(Routes.ARG_QUERY) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument(Routes.ARG_CATEGORY) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument(Routes.ARG_AREA) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                SearchResultScreen(
                    onRecipeClick = { recipeKey ->
                        navController.navigate(Routes.detail(recipeKey))
                    }
                )
            }
            composable(
                route = Routes.DETAIL,
                arguments = listOf(
                    navArgument(Routes.ARG_RECIPE_KEY) {
                        type = NavType.StringType
                    }
                )
            ) { entry ->
                DetailScreen(
                    recipeKey = entry.arguments?.getString(Routes.ARG_RECIPE_KEY).orEmpty(),
                    onNavigateToShopping = {
                        navController.navigateToBottomTab(Routes.SHOPPING)
                    }
                )
            }
            composable(
                route = Routes.COOK_MODE,
                arguments = listOf(
                    navArgument(Routes.ARG_RECIPE_KEY) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                CookModeScreen(
                    recipeKey = entry.arguments?.getString(Routes.ARG_RECIPE_KEY)
                )
            }
            composable(route = Routes.FAVORITE) {
                FavoriteScreen(
                    onRecipeClick = { recipeKey ->
                        navController.navigate(Routes.detail(recipeKey))
                    }
                )
            }
            composable(route = Routes.SHOPPING) {
                ShoppingScreen()
            }
            composable(route = Routes.MY_RECIPES) {
                MyRecipesScreen()
            }
            composable(
                route = Routes.RECIPE_FORM,
                arguments = listOf(
                    navArgument(Routes.ARG_RECIPE_KEY) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                RecipeFormScreen(
                    recipeKey = entry.arguments?.getString(Routes.ARG_RECIPE_KEY)
                )
            }
            composable(route = Routes.PROFILE) {
                ProfileScreen(
                    onNavigateToLogin = {
                        navController.navigateToLoginClearingBackStack()
                    },
                    onNavigateToAbout = {
                        navController.navigate(Routes.ABOUT) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(route = Routes.ABOUT) {
                AboutScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}

private fun NavHostController.navigateToBottomTab(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

internal fun NavHostController.navigateToHomeClearingLogin() {
    navigate(Routes.HOME) {
        popUpTo(Routes.LOGIN) {
            inclusive = true
        }
        launchSingleTop = true
    }
}

internal fun NavHostController.navigateToLoginClearingBackStack() {
    navigate(Routes.LOGIN) {
        popUpTo(graph.id) {
            inclusive = true
        }
        launchSingleTop = true
    }
}
