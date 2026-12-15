package com.saffatchat.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import io.getstream.chat.android.compose.ui.theme.ChatTheme
import io.getstream.video.android.compose.theme.VideoTheme

private val LightColors = lightColorScheme(
    primary = Color(0xFF075E54),
    onPrimary = Color.White,
    secondary = Color(0xFF25D366),
    background = Color(0xFFECE5DD),
    surface = Color.White,
    onSurface = Color(0xFF111B21),
    error = Color(0xFFD93025)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF1F2C34),
    onPrimary = Color(0xFFE9EDEF),
    secondary = Color(0xFF00A884),
    background = Color(0xFF0B141A),
    surface = Color(0xFF202C33),
    onSurface = Color(0xFFE9EDEF),
    error = Color(0xFFF28B82)
)

@Composable
fun SaffatTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors) {
        ChatTheme(isInDarkMode = dark) {
            VideoTheme {
                content()
            }
        }
    }
}
