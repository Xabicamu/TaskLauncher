package com.example.tasklauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.activity.compose.BackHandler
import com.example.tasklauncher.ui.LauncherScreen
import com.example.tasklauncher.ui.LauncherViewModel
import com.example.tasklauncher.ui.SettingsScreen
import com.example.tasklauncher.ui.theme.TaskLauncherTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: LauncherViewModel = viewModel()
            val themePref by viewModel.themePref.collectAsState()
            
            TaskLauncherTheme(themePref = themePref) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var currentScreen by remember { mutableStateOf(Screen.Launcher) }

                    val lifecycleOwner = LocalLifecycleOwner.current
                    DisposableEffect(lifecycleOwner) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_RESUME) {
                                currentScreen = Screen.Launcher
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                        }
                    }

                    when (currentScreen) {
                        Screen.Launcher -> {
                            BackHandler(true) {
                                // Do nothing. This is the home screen, pressing back should not close the launcher.
                            }
                            LauncherScreen(
                                viewModel = viewModel,
                                onNavigateToSettings = { currentScreen = Screen.Settings }
                            )
                        }
                        Screen.Settings -> {
                            BackHandler(true) {
                                currentScreen = Screen.Launcher
                            }
                            SettingsScreen(
                                viewModel = viewModel,
                                onNavigateBack = { currentScreen = Screen.Launcher }
                            )
                        }
                    }
                }
            }
        }
    }
}

enum class Screen {
    Launcher,
    Settings
}