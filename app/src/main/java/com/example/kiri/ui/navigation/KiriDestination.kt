package com.example.kiri.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.ui.graphics.vector.ImageVector

sealed class KiriDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Home : KiriDestination("home", "Ana Sayfa", Icons.Filled.Home)
    data object Tools : KiriDestination("tools", "Araçlar", Icons.Filled.Build)
    data object Jar : KiriDestination("jar", "Kavanozum", Icons.Filled.Favorite)

    companion object {
        val bottomTabs = listOf(Home, Tools, Jar)
    }
}