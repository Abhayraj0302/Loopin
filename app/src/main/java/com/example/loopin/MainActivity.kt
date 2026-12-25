package com.example.loopin

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.example.loopin.navigation.NavGraph
import com.example.loopin.presentation.main.MainViewModel
import com.example.loopin.ui.components.BrandHeader
import com.example.loopin.ui.theme.BgBase
import com.example.loopin.ui.theme.LoopInTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is always dark, so the system bar icons must always be light.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            LoopInTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BgBase
                ) {
                    val viewModel: MainViewModel = hiltViewModel()
                    val startDestination by viewModel.startDestination.collectAsStateWithLifecycle()

                    val destination = startDestination
                    if (destination == null) {
                        // Shown for a moment on first launch while the session is checked.
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            BrandHeader()
                        }
                    } else {
                        val navController = rememberNavController()
                        NavGraph(navController, startDestination = destination)
                    }
                }
            }
        }
    }
}