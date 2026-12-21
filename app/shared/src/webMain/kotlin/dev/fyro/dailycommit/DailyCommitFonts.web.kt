package dev.fyro.dailycommit

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily

@Composable
actual fun rememberGeistFontFamily(): FontFamily = rememberVariableGeistFontFamily()

@Composable
actual fun rememberGeistMonoFontFamily(): FontFamily = rememberVariableGeistMonoFontFamily()
