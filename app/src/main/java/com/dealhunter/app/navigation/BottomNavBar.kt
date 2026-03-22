package com.dealhunter.app.navigation

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dealhunter.app.core.ui.theme.DealHunterTheme
import com.dealhunter.app.core.ui.theme.GlassBorder
import com.dealhunter.app.core.ui.theme.GlassSurface
import com.dealhunter.app.core.ui.theme.OnSurfaceVariant
import com.dealhunter.app.core.ui.theme.Primary
import com.dealhunter.app.core.ui.theme.Surface

@Composable
fun BottomNavBar(
    navController: NavController,
    modifier: Modifier = Modifier,
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Find which bottom tab owns the current back stack
    // by checking which tab route is closest to the top
    val currentBackStack = navController.currentBackStack.value
    val activeTabRoute = bottomNavItems
        .map { it.screen.route }
        .lastOrNull { tabRoute -> currentBackStack.any { it.destination.route == tabRoute } }

    // Frosted glass background: use RenderEffect on API 31+,
    // solid fallback for older versions
    val containerColor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        GlassSurface  // 80% opacity — RenderEffect handles blur behind
    } else {
        Surface       // Solid fallback
    }

    NavigationBar(
        modifier = modifier,
        containerColor = containerColor,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets(0),
    ) {
        bottomNavItems.forEach { item ->
            val selected = activeTabRoute == item.screen.route

            val iconTint by animateColorAsState(
                targetValue = if (selected) Primary else OnSurfaceVariant,
                animationSpec = spring(),
                label = "icon_tint_${item.label}",
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) Primary else OnSurfaceVariant,
                animationSpec = spring(),
                label = "text_color_${item.label}",
            )

            NavigationBarItem(
                selected = selected,
                onClick = {
                    // Check if this tab is already in the current back stack
                    val tabInBackStack = navController.currentBackStack.value.any {
                        it.destination.route == item.screen.route
                    }

                    if (tabInBackStack) {
                        // Tab is in the stack — pop any child screens to reach the tab root
                        navController.popBackStack(item.screen.route, inclusive = false)
                    } else {
                        // Switch to a different tab
                        navController.navigate(item.screen.route) {
                            popUpTo(Screen.Home.route) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.icon,
                        contentDescription = item.label,
                        tint = iconTint,
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        color = textColor,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Primary,
                    selectedTextColor = Primary,
                    unselectedIconColor = OnSurfaceVariant,
                    unselectedTextColor = OnSurfaceVariant,
                    indicatorColor = Primary.copy(alpha = 0.15f),
                ),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF080B14)
@Composable
private fun BottomNavBarPreview() {
    DealHunterTheme {
        BottomNavBar(navController = rememberNavController())
    }
}
