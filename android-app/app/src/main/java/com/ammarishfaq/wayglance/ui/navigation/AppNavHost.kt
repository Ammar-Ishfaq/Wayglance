package com.ammarishfaq.wayglance.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ammarishfaq.wayglance.ui.screens.connection.ConnectionScreen
import com.ammarishfaq.wayglance.ui.screens.main.MainTabsScreen
import com.ammarishfaq.wayglance.ui.screens.onboarding.OnboardingScreen

@Composable
fun AppNavHost(startDestination: String) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = startDestination) {
        composable(NavRoutes.Onboarding.route) {
            OnboardingScreen(
                onFinish = {
                    navController.navigate(NavRoutes.Connection.route) {
                        popUpTo(NavRoutes.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }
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
