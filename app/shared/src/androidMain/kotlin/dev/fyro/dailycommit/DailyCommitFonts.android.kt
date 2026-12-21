package dev.fyro.dailycommit

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import dev.fyro.dailycommit.app.shared.R

@Composable
actual fun rememberGeistFontFamily(): FontFamily =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        rememberVariableGeistFontFamily()
    } else {
        remember {
            FontFamily(
                Font(R.font.geist_regular, weight = FontWeight.Normal),
                Font(R.font.geist_medium, weight = FontWeight.Medium),
                Font(R.font.geist_semibold, weight = FontWeight.SemiBold),
                Font(R.font.geist_bold, weight = FontWeight.Bold),
            )
        }
    }

@Composable
actual fun rememberGeistMonoFontFamily(): FontFamily =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        rememberVariableGeistMonoFontFamily()
    } else {
        remember {
            FontFamily(
                Font(R.font.geist_mono_regular, weight = FontWeight.Normal),
                Font(R.font.geist_mono_medium, weight = FontWeight.Medium),
                Font(R.font.geist_mono_semibold, weight = FontWeight.SemiBold),
                Font(R.font.geist_mono_bold, weight = FontWeight.Bold),
            )
        }
    }
