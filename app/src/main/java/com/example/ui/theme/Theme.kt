package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = DiscordBlurple,
    secondary = DiscordGreen,
    tertiary = DiscordYellow,
    background = ChatBg,
    surface = ChannelBarBg,
    onPrimary = TextPrimary,
    onSecondary = TextPrimary,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    surfaceVariant = ServerBarBg,
    onSurfaceVariant = TextSecondary,
    error = DiscordRed
  )

private val LightColorScheme = DarkColorScheme // Always use dark scheme for premium gaming immersive experience

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force dark theme by default for the authentic gaming vibe
  dynamicColor: Boolean = false, // Always enforce our exact aesthetic palette
  content: @Composable () -> Unit,
) {
  val colorScheme = DarkColorScheme // Force dark theme


  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
