package com.example.loopin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.example.loopin.navigation.NavGraph
import com.example.loopin.navigation.Routes
import com.example.loopin.ui.theme.BgBase
import com.example.loopin.ui.theme.LoopInTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LoopInTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BgBase
                ) {
                    val navController = rememberNavController()
                    NavGraph(navController, startDestination = Routes.LOGIN.route)
                }
            }
        }
    }
}
