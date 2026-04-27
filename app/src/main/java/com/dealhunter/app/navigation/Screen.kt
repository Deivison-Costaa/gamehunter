package com.dealhunter.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(
    val route: String,
) {
    // Bottom nav destinations
    data object Home : Screen("home")

    data object Search : Screen("search")

    data object Deals : Screen("deals") {
        const val ROUTE_WITH_ARGS = "deals?storeId={storeId}"

        fun createRoute(storeId: String? = null): String = if (storeId != null) "deals?storeId=$storeId" else "deals"
    }

    data object MyList : Screen("my-list")

    data object FreeGames : Screen("free-games")

    // Detail screens
    data object GameDetail : Screen("game/{gameId}") {
        fun createRoute(gameId: String) = "game/$gameId"
    }

    data object MediaViewer : Screen("game/{gameId}/media/{mediaIndex}") {
        fun createRoute(
            gameId: String,
            mediaIndex: Int,
        ) = "game/$gameId/media/$mediaIndex"
    }

    // Other screens (accessible via AppBar/drawer)
    data object Wishlist : Screen("wishlist")

    data object Collection : Screen("collection")

    data object Stores : Screen("stores")

    data object Settings : Screen("settings")
}

// Bottom navigation items definition
data class BottomNavItem(
    val screen: Screen,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
)

val bottomNavItems =
    listOf(
        BottomNavItem(
            screen = Screen.Home,
            label = "Home",
            icon = Icons.Rounded.Home,
        ),
        BottomNavItem(
            screen = Screen.Search,
            label = "Busca",
            icon = Icons.Rounded.Search,
        ),
        BottomNavItem(
            screen = Screen.Deals,
            label = "Deals",
            icon = Icons.Rounded.LocalOffer,
        ),
        BottomNavItem(
            screen = Screen.MyList,
            label = "Lista",
            icon = Icons.Rounded.BookmarkBorder,
        ),
        BottomNavItem(
            screen = Screen.FreeGames,
            label = "Gratuitos",
            icon = Icons.Rounded.CardGiftcard,
        ),
        BottomNavItem(
            screen = Screen.Stores,
            label = "Lojas",
            icon = Icons.Rounded.Storefront,
        ),
    )
