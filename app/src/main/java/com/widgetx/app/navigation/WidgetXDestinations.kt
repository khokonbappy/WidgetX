package com.widgetx.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class WidgetXDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME("home", "Home", Icons.Rounded.Home),
    EXPLORE("explore", "Explore", Icons.Rounded.Explore),
    CREATE("create", "Create", Icons.Rounded.AddBox),
    AI_DESIGNER("ai_designer", "AI", Icons.Rounded.AutoAwesome),
    MY_WIDGETS("my_widgets", "Library", Icons.Rounded.Dashboard),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings),
}
