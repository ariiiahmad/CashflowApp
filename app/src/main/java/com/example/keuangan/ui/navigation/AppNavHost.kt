package com.example.keuangan.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.navArgument
import com.example.keuangan.R
import com.example.keuangan.ui.categories.CategoriesScreen
import com.example.keuangan.ui.history.HistoryScreen
import com.example.keuangan.ui.history.MonthDetailScreen
import com.example.keuangan.ui.home.HomeScreen
import com.example.keuangan.ui.transaction.AddEditTransactionScreen

private object Routes {
    const val HOME = "home"
    const val HISTORY = "history"
    const val CATEGORIES = "categories"
    const val EDIT = "edit?id={id}"
    const val MONTH = "month/{month}"

    fun edit(id: Long = -1L) = "edit?id=$id"
    fun month(month: String) = "month/$month"
}

private data class TopLevelDestination(
    val route: String,
    @StringRes val label: Int,
    val icon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(Routes.HOME, R.string.nav_home, Icons.Filled.Home),
    TopLevelDestination(Routes.HISTORY, R.string.nav_history, Icons.Filled.History),
    TopLevelDestination(Routes.CATEGORIES, R.string.nav_categories, Icons.Filled.Category),
)

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        // Each screen's own Scaffold handles the system bar insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (topLevelDestinations.any { it.route == currentRoute }) {
                NavigationBar {
                    topLevelDestinations.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = null) },
                            label = { Text(stringResource(dest.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onAdd = { navController.navigate(Routes.edit()) },
                    onEdit = { navController.navigate(Routes.edit(it)) },
                )
            }
            composable(Routes.HISTORY) {
                HistoryScreen(onMonthClick = { navController.navigate(Routes.month(it)) })
            }
            composable(Routes.CATEGORIES) {
                CategoriesScreen()
            }
            composable(
                route = Routes.EDIT,
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: -1L
                AddEditTransactionScreen(
                    transactionId = id.takeIf { it > 0 },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = Routes.MONTH,
                arguments = listOf(navArgument("month") { type = NavType.StringType }),
            ) { entry ->
                val month = entry.arguments?.getString("month").orEmpty()
                MonthDetailScreen(
                    month = month,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.edit(it)) },
                )
            }
        }
    }
}
