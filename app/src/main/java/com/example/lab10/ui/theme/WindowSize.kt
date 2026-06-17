package com.example.lab10.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

enum class WindowWidthSizeClass { Compact, Medium, Expanded }

@Composable
fun rememberWindowWidthSizeClass(): WindowWidthSizeClass {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    return when {
        screenWidthDp < 600 -> WindowWidthSizeClass.Compact
        screenWidthDp < 840 -> WindowWidthSizeClass.Medium
        else                 -> WindowWidthSizeClass.Expanded
    }
}
