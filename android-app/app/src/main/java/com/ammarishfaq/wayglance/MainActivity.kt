package com.ammarishfaq.wayglance

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ammarishfaq.wayglance.ui.navigation.AppNavHost
import com.ammarishfaq.wayglance.ui.theme.MapWatchTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MapWatchTheme {
                AppNavHost()
            }
        }
    }
}
