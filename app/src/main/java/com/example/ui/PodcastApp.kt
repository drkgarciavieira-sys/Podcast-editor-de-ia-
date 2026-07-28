package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.ConfigScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.PythonCodeViewerScreen
import com.example.ui.screens.StudioPreviewScreen
import com.example.ui.theme.StudioPrimary
import com.example.ui.theme.StudioSecondary
import com.example.ui.theme.StudioSurface

@Composable
fun PodcastApp(viewModel: MainViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val activeCamera by viewModel.activeCamera.collectAsStateWithLifecycle()
    val activeSpeaker by viewModel.activeSpeaker.collectAsStateWithLifecycle()
    val currentTime by viewModel.currentTime.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val processingProgress by viewModel.processingProgress.collectAsStateWithLifecycle()
    val terminalLogs by viewModel.terminalLogs.collectAsStateWithLifecycle()
    val projectsList by viewModel.projectsList.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar(
                containerColor = StudioSurface,
                contentColor = Color.White
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { viewModel.selectTab(0) },
                    icon = { Icon(Icons.Default.Videocam, contentDescription = "Estúdio") },
                    label = { Text("Estúdio") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = StudioPrimary,
                        selectedTextColor = StudioPrimary,
                        indicatorColor = StudioPrimary.copy(alpha = 0.2f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { viewModel.selectTab(1) },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Configuração") },
                    label = { Text("Config") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = StudioSecondary,
                        selectedTextColor = StudioSecondary,
                        indicatorColor = StudioSecondary.copy(alpha = 0.2f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { viewModel.selectTab(2) },
                    icon = { Icon(Icons.Default.Terminal, contentDescription = "Terminal Python") },
                    label = { Text("Python CLI") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = StudioSecondary,
                        selectedTextColor = StudioSecondary,
                        indicatorColor = StudioSecondary.copy(alpha = 0.2f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { viewModel.selectTab(3) },
                    icon = { Icon(Icons.Default.FolderSpecial, contentDescription = "Projetos") },
                    label = { Text("Projetos") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = StudioPrimary,
                        selectedTextColor = StudioPrimary,
                        indicatorColor = StudioPrimary.copy(alpha = 0.2f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> StudioPreviewScreen(
                    viewModel = viewModel,
                    activeCamera = activeCamera,
                    activeSpeaker = activeSpeaker,
                    currentTime = currentTime,
                    totalDuration = viewModel.totalDuration,
                    isPlaying = isPlaying,
                    isProcessing = isProcessing,
                    processingProgress = processingProgress
                )
                1 -> ConfigScreen(
                    viewModel = viewModel,
                    config = config
                )
                2 -> PythonCodeViewerScreen(
                    viewModel = viewModel,
                    terminalLogs = terminalLogs
                )
                3 -> ProjectsScreen(
                    viewModel = viewModel,
                    projects = projectsList
                )
            }
        }
    }
}
