package com.ammarishfaq.wayglance.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ammarishfaq.wayglance.ui.screens.connection.ConnectionScreen
import com.ammarishfaq.wayglance.ui.screens.demo.DemoScreen
import com.ammarishfaq.wayglance.ui.screens.home.HomeScreen
import com.ammarishfaq.wayglance.ui.screens.preview.PreviewScreen
import com.ammarishfaq.wayglance.ui.screens.settings.SettingsScreen

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = NavRoutes.Connection.route) {
        composable(NavRoutes.Connection.route) {
            ConnectionScreen(
                onConnected = { navController.navigate(NavRoutes.Home.route) },
                onSettings = { navController.navigate(NavRoutes.Settings.route) }
            )
        }
        composable(NavRoutes.Home.route) {
            HomeScreen(
                onPreview = { navController.navigate(NavRoutes.Preview.route) },
                onSettings = { navController.navigate(NavRoutes.Settings.route) },
                onDemo = { navController.navigate(NavRoutes.Demo.route) }
            )
        }
        composable(NavRoutes.Preview.route) {
            PreviewScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.Settings.route) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.Demo.route) {
            DemoScreen(onBack = { navController.popBackStack() })
        }
    }
}
