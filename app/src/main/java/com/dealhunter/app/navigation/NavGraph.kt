package com.dealhunter.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.dealhunter.app.feature.collection.presentation.CollectionScreen
import com.dealhunter.app.feature.deals.presentation.DealsScreen
import com.dealhunter.app.feature.events.presentation.EventsScreen
import com.dealhunter.app.feature.freegames.presentation.FreeGamesScreen
import com.dealhunter.app.feature.gamedetail.presentation.GameDetailScreen
import com.dealhunter.app.feature.home.presentation.HomeScreen
import com.dealhunter.app.feature.mediaviewer.presentation.MediaViewerScreen
import com.dealhunter.app.feature.mylist.presentation.MyListScreen
import com.dealhunter.app.feature.search.presentation.SearchScreen
import com.dealhunter.app.feature.settings.presentation.SettingsScreen
import com.dealhunter.app.feature.stores.presentation.StoresScreen
import com.dealhunter.app.feature.wishlist.presentation.WishlistScreen

private const val DEEP_LINK_BASE = "dealHunter://"

@Composable
fun DealHunterNavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    onHideBottomBar: () -> Unit = {},
    onShowBottomBar: () -> Unit = {},
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier,
    ) {
        // ─── Bottom Nav Screens ─────────────────────────────────────────────

        composable(
            route = Screen.Home.route,
            deepLinks = listOf(navDeepLink { uriPattern = "${DEEP_LINK_BASE}home" }),
        ) {
            HomeScreen(
                onGameClick = { gameId ->
                    navController.navigate(Screen.GameDetail.createRoute(gameId))
                },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                onNavigateToDeals = { navController.navigate(Screen.Deals.route) },
                onNavigateToEvents = { navController.navigate(Screen.Events.route) },
            )
        }

        composable(
            route = Screen.Search.route,
            deepLinks = listOf(navDeepLink { uriPattern = "${DEEP_LINK_BASE}search" }),
        ) {
            SearchScreen(
                onGameClick = { gameId ->
                    navController.navigate(Screen.GameDetail.createRoute(gameId))
                },
            )
        }

        composable(
            route = Screen.Deals.route,
            deepLinks =
                listOf(
                    navDeepLink {
                        uriPattern = "${DEEP_LINK_BASE}deals?store={storeId}&minDiscount={value}"
                    },
                ),
        ) {
            DealsScreen(
                onGameClick = { gameId ->
                    navController.navigate(Screen.GameDetail.createRoute(gameId))
                },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
            )
        }

        composable(
            route = Screen.MyList.route,
            deepLinks = listOf(navDeepLink { uriPattern = "${DEEP_LINK_BASE}my-list" }),
        ) {
            MyListScreen(
                onGameClick = { gameId ->
                    navController.navigate(Screen.GameDetail.createRoute(gameId))
                },
            )
        }

        composable(
            route = Screen.FreeGames.route,
            deepLinks = listOf(navDeepLink { uriPattern = "${DEEP_LINK_BASE}free-games" }),
        ) {
            FreeGamesScreen(
                onGameClick = { gameId ->
                    navController.navigate(Screen.GameDetail.createRoute(gameId))
                },
            )
        }

        // ─── Detail Screens ─────────────────────────────────────────────────

        composable(
            route = Screen.GameDetail.route,
            arguments =
                listOf(
                    navArgument("gameId") {
                        type = NavType.StringType
                        // nullable + defaultValue evitam IllegalArgumentException quando um
                        // deep link chega sem o segmento de path (ex.: dealHunter://game/).
                        nullable = true
                        defaultValue = null
                    },
                ),
            deepLinks =
                listOf(
                    navDeepLink { uriPattern = "${DEEP_LINK_BASE}game/{gameId}" },
                    navDeepLink { uriPattern = "${DEEP_LINK_BASE}price-alert/{gameId}" },
                ),
        ) { backStackEntry ->
            val gameId = backStackEntry.arguments
                ?.getString("gameId")
                ?.takeIf { it.isNotBlank() && it != "null" }
                ?: return@composable
            GameDetailScreen(
                gameId = gameId,
                onBackClick = { navController.popBackStack() },
                onMediaClick = { mediaIndex ->
                    navController.navigate(Screen.MediaViewer.createRoute(gameId, mediaIndex))
                },
                onGameClick = { targetGameId ->
                    navController.navigate(Screen.GameDetail.createRoute(targetGameId))
                },
                onHideBottomBar = onHideBottomBar,
                onShowBottomBar = onShowBottomBar,
            )
        }

        composable(
            route = Screen.MediaViewer.route,
            arguments =
                listOf(
                    navArgument("gameId") { type = NavType.StringType },
                    navArgument("mediaIndex") {
                        type = NavType.IntType
                        defaultValue = 0
                    },
                ),
            deepLinks =
                listOf(
                    navDeepLink { uriPattern = "${DEEP_LINK_BASE}game/{gameId}/media/{mediaIndex}" },
                ),
        ) { backStackEntry ->
            val gameId = backStackEntry.arguments?.getString("gameId") ?: return@composable
            val mediaIndex = backStackEntry.arguments?.getInt("mediaIndex") ?: 0
            MediaViewerScreen(
                onBackClick = { navController.popBackStack() },
            )
        }

        // ─── Other Screens ──────────────────────────────────────────────────

        composable(route = Screen.Wishlist.route) {
            WishlistScreen()
        }

        composable(route = Screen.Collection.route) {
            CollectionScreen()
        }

        composable(route = Screen.Stores.route) {
            StoresScreen(
                onStoreClick = { navController.navigate(Screen.Deals.route) },
            )
        }

        composable(
            route = Screen.Events.route,
            deepLinks = listOf(navDeepLink { uriPattern = "${DEEP_LINK_BASE}events" }),
        ) {
            EventsScreen(
                onBackClick = { navController.popBackStack() },
            )
        }

        composable(
            route = Screen.Settings.route,
            deepLinks =
                listOf(
                    navDeepLink { uriPattern = "${DEEP_LINK_BASE}settings/api-keys" },
                    navDeepLink { uriPattern = "${DEEP_LINK_BASE}settings/notifications" },
                ),
        ) {
            SettingsScreen(onBackClick = { navController.popBackStack() })
        }
    }
}
