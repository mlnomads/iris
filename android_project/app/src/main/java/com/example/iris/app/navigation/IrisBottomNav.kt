package com.example.iris.app.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.iris.app.theme.IrisColors
import com.example.iris.app.theme.IrisTheme

/**
 * Bottom navigation item descriptor.
 */
data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

/** The three root bottom nav destinations. */
val irisBottomNavItems = listOf(
    BottomNavItem(
        route = IrisRoutes.GALLERY,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home",
    ),
    BottomNavItem(
        route = "clusters", // Future screen — placeholder route
        label = "Clusters",
        selectedIcon = Icons.Filled.Hub,
        unselectedIcon = Icons.Outlined.Hub,
        testTag = "nav_clusters",
    ),
    BottomNavItem(
        route = IrisRoutes.SETTINGS,
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings",
    ),
)

/**
 * Iris Bottom Navigation Bar — glassmorphic bottom nav.
 *
 * Features:
 * • Semi-transparent background with glass border on top
 * • Animated icon/label color transitions
 * • Active dot indicator beneath selected item
 *
 * @param navController The navigation controller to observe and navigate.
 * @param modifier      Layout modifier.
 */
@Composable
fun IrisBottomNav(
    navController: NavController,
    modifier: Modifier = Modifier,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    NavigationBar(
        modifier = modifier
            .border(
                width = 1.dp,
                color = IrisColors.GlassBorder,
            )
            .testTag("iris_bottom_nav"),
        containerColor = IrisColors.GlassSurfaceStrong,
        contentColor = IrisColors.TextPrimary,
        tonalElevation = 0.dp,
    ) {
        irisBottomNavItems.forEach { item ->
            val isSelected = currentRoute == item.route

            val iconTint by animateColorAsState(
                targetValue = if (isSelected) IrisColors.ActiveCyan else IrisColors.TextSecondary,
                animationSpec = tween(250),
                label = "navIconColor_${item.label}",
            )

            NavigationBarItem(
                selected = isSelected,
                onClick = {
                    if (currentRoute != item.route) {
                        navController.navigate(item.route) {
                            // Pop up to the start destination so we don't build up
                            // a huge back stack of bottom-nav destinations
                            popUpTo(IrisRoutes.GALLERY) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = iconTint,
                            modifier = Modifier.size(24.dp),
                        )
                        // Active dot indicator
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .offset(y = 14.dp)
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(IrisColors.ActiveCyan),
                            )
                        }
                    }
                },
                label = {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = iconTint,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = IrisColors.ActiveCyan,
                    unselectedIconColor = IrisColors.TextSecondary,
                    selectedTextColor = IrisColors.ActiveCyan,
                    unselectedTextColor = IrisColors.TextSecondary,
                    indicatorColor = IrisColors.ActiveCyan.copy(alpha = 0.1f),
                ),
                modifier = Modifier.testTag(item.testTag),
            )
        }
    }
}

// ── Previews ──────────────────────────────────────────────────────

@Preview(showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun IrisBottomNavPreview() {
    IrisTheme {
        IrisBottomNav(navController = rememberNavController())
    }
}
