package com.ammarishfaq.wayglance.ui.navigation

sealed class NavRoutes(val route: String) {
    data object Connection : NavRoutes("connection")
    data object Main : NavRoutes("main")
    data object Home : NavRoutes("home")
    data object Preview : NavRoutes("preview")
    data object Settings : NavRoutes("settings")
    data object Demo : NavRoutes("demo")
}
