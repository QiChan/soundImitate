package com.soundimitate.features.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.*
import androidx.navigation.compose.rememberNavController
import com.soundimitate.features.voices.VoicesScreen
import com.soundimitate.features.speak.SpeakScreen
import com.soundimitate.features.record.RecordScreen
import com.soundimitate.features.settings.SettingsScreen
import com.soundimitate.features.clone.CloneScreen
import com.soundimitate.features.editor.AudioEditorScreen
import com.soundimitate.features.player.PlayerScreen

val LocalViewModelFactory = staticCompositionLocalOf<com.soundimitate.viewmodel.ViewModelFactory> { error("ViewModelFactory not provided") }

@Composable
fun MainNavigation(viewModelFactory: Any) {
    val navController = rememberNavController()
    val factory = viewModelFactory as com.soundimitate.viewmodel.ViewModelFactory

    CompositionLocalProvider(LocalViewModelFactory provides factory) {
    NavHost(
        navController = navController,
        startDestination = "voices"
    ) {
        composable("voices") {
            VoicesScreen(
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable("speak") {
            SpeakScreen(
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable("record") {
            RecordScreen(
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable("settings") {
            SettingsScreen()
        }
        composable("clone") {
            CloneScreen(
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable("editor") {
            AudioEditorScreen()
        }
        composable("player/{audioPath}") { backStackEntry ->
            val audioPath = backStackEntry.arguments?.getString("audioPath")
            PlayerScreen(
                audioPath = audioPath,
                onNavigate = { route -> navController.navigate(route) }
            )
        }
    }
    }
}
