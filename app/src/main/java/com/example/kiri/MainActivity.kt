package com.example.kiri

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kiri.ui.KiriViewModel
import com.example.kiri.ui.home.HomeScreen
import com.example.kiri.ui.jar.JarScreen
import com.example.kiri.ui.onboarding.OnboardingScreen
import com.example.kiri.ui.theme.KiriTheme
import com.example.kiri.ui.tools.ToolsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val kiriViewModel: KiriViewModel = viewModel()
            val preferencesState by kiriViewModel.preferencesState.collectAsState()
            val sessionSkipped by kiriViewModel.sessionSkipped.collectAsState()
            var completedJustNow by remember { mutableStateOf(false) }

            val prefs = preferencesState
            val darkTheme = when (prefs?.themeMode) {
                "light" -> false
                "dark" -> true
                else -> isSystemInDarkTheme()
            }

            KiriTheme(darkTheme = darkTheme) {
                if (prefs == null) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Box(modifier = Modifier.fillMaxSize())
                    }
                } else if (!prefs.isPreferencesSet && !sessionSkipped && !completedJustNow) {
                    OnboardingScreen(
                        onCompleted = { completedJustNow = true },
                        viewModel = kiriViewModel
                    )
                } else {
                    KiriMainScaffold(viewModel = kiriViewModel)
                }
            }
        }
    }
}

@Composable
private fun KiriMainScaffold(viewModel: KiriViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var requestedToolCode by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 0) Icons.Rounded.Home else Icons.Outlined.Home,
                            contentDescription = "Ana Sayfa"
                        )
                    },
                    label = { Text("Ana Sayfa") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = {
                        requestedToolCode = null
                        selectedTab = 1
                    },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 1) Icons.Rounded.Build else Icons.Outlined.Build,
                            contentDescription = "Araçlar"
                        )
                    },
                    label = { Text("Araçlar") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 2) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Kavanoz"
                        )
                    },
                    label = { Text("Kavanoz") }
                )
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> HomeScreen(
                onNavigateToTools = { toolStyleCode ->
                    requestedToolCode = toolStyleCode
                    selectedTab = 1
                },
                modifier = Modifier.padding(innerPadding),
                viewModel = viewModel
            )
            1 -> ToolsScreen(
                initialToolCode = requestedToolCode,
                onToolOpened = { requestedToolCode = null },
                modifier = Modifier.padding(innerPadding),
                viewModel = viewModel
            )
            2 -> JarScreen(
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}