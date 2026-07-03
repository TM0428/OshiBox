package com.tm428.oshibox.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.tm428.oshibox.ui.detail.ItemDetailScreen
import com.tm428.oshibox.ui.edit.ItemEditScreen
import com.tm428.oshibox.ui.home.HomeScreen
import com.tm428.oshibox.ui.home.HomeViewModel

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
        composable<ItemDetailRoute> { entry ->
            // ホームのnavエントリに紐づくHomeViewModel（一覧画面と同一インスタンス）
            val homeEntry = remember(entry) { navController.getBackStackEntry<HomeRoute>() }
            val homeViewModel: HomeViewModel =
                viewModel(viewModelStoreOwner = homeEntry, factory = HomeViewModel.Factory)
            ItemDetailScreen(
                onBack = { navController.popBackStack() },
                onEdit = { itemId -> navController.navigate(ItemEditRoute(itemId = itemId)) },
                onTagClick = { tag ->
                    homeViewModel.applyTagFilter(tag)
                    navController.popBackStack<HomeRoute>(inclusive = false)
                },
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
