package io.github.khajavi.praytime

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.khajavi.praytime.ui.MainScreen
import io.github.khajavi.praytime.ui.MainViewModel
import io.github.khajavi.praytime.ui.MapPickerScreen
import io.github.khajavi.praytime.ui.SettingsScreen
import io.github.khajavi.praytime.ui.SettingsViewModel
import io.github.khajavi.praytime.ui.theme.PrayTimeTheme

/**
 * Single activity entry point for PrayTime with Compose edge-to-edge layout and navigation.
 */
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PrayTimeTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PrayTimeNavGraph(
                        mainViewModel = mainViewModel,
                        settingsViewModel = settingsViewModel
                    )
                }
            }
        }
    }
}

@Composable
fun PrayTimeNavGraph(
    mainViewModel: MainViewModel,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "main",
        modifier = modifier
    ) {
        composable("main") {
            MainScreen(
                viewModel = mainViewModel,
                onNavigateToSettings = { navController.navigate("settings") }
            )
        }

        composable("settings") {
            SettingsScreen(
                viewModel = settingsViewModel,
                onNavigateBack = { navController.popBackStack() },
                onOpenMapPicker = { navController.navigate("map_picker") }
            )
        }

        composable("map_picker") {
            MapPickerScreen(
                viewModel = settingsViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
