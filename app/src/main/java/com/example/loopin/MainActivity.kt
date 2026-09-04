package com.example.loopin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.example.loopin.navigation.NavGraph
import com.example.loopin.presentation.main.MainViewModel
import com.example.loopin.ui.theme.BgBase
import com.example.loopin.ui.theme.LoopInTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}
                .launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            LoopInTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BgBase
                ) {
                    val viewModel: MainViewModel = hiltViewModel()
                    val startDestination by viewModel.startDestination.collectAsStateWithLifecycle()

                    if (startDestination != null) {
                        val navController = rememberNavController()
                        NavGraph(navController, startDestination = startDestination!!)
                    }
                }
            }
        }
    }
}