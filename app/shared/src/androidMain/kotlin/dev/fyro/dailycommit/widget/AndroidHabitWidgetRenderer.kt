package dev.fyro.dailycommit.widget

import android.content.Context
import android.content.res.AssetManager
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import dev.fyro.dailycommit.resources.Res

private const val ASSETS_URI = "file:///android_asset/"

/** Uses the fonts of the app, which are otherwise only available in the composition. */
fun HabitWidgetRenderer(context: Context): HabitWidgetRenderer =
    HabitWidgetRenderer(
        sans = context.assets.fontFamily("font/geist_variable.ttf"),
        mono = context.assets.fontFamily("font/geist_mono_variable.ttf"),
        fontFamilyResolver = createFontFamilyResolver(context),
    )

private fun AssetManager.fontFamily(resource: String): FontFamily {
    val path = Res.getUri(resource).removePrefix(ASSETS_URI)
    return FontFamily(
        listOf(FontWeight.Medium, FontWeight.SemiBold).map { weight ->
            Font(path, this, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
        },
    )
}
