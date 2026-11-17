package com.ammarishfaq.wayglance.ui.navigation

sealed class NavRoutes(val route: String) {
    data object Onboarding : NavRoutes("onboarding")
    data object Connection : NavRoutes("connection")
    data object Main : NavRoutes("main")
}
