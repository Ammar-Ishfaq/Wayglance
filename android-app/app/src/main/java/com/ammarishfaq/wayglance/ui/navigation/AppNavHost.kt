package com.ammarishfaq.wayglance.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ammarishfaq.wayglance.ui.screens.connection.ConnectionScreen
import com.ammarishfaq.wayglance.ui.screens.main.MainTabsScreen

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = NavRoutes.Connection.route) {
        composable(NavRoutes.Connection.route) {
            ConnectionScreen(
                onEnter = {
                    navController.navigate(NavRoutes.Main.route) {
                        popUpTo(NavRoutes.Connection.route) { inclusive = true }
                    }
                }
            )
        }
        composable(NavRoutes.Main.route) {
            MainTabsScreen()
        }
    }
}
