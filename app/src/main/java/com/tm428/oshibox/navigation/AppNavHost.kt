package com.tm428.oshibox.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.tm428.oshibox.ui.detail.ItemDetailScreen
import com.tm428.oshibox.ui.edit.ItemEditScreen
import com.tm428.oshibox.ui.home.HomeScreen

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = HomeRoute) {
        composable<HomeRoute> {
            HomeScreen(
                onItemClick = { itemId -> navController.navigate(ItemDetailRoute(itemId)) },
                onAddClick = { navController.navigate(ItemEditRoute()) },
                onNavigateToEdit = { route -> navController.navigate(route) },
            )
        }
        composable<ItemDetailRoute> {
            ItemDetailScreen(
                onBack = { navController.popBackStack() },
                onEdit = { itemId -> navController.navigate(ItemEditRoute(itemId = itemId)) },
            )
        }
        composable<ItemEditRoute> {
            ItemEditScreen(
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }
    }
}
