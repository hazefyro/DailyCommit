package dev.fyro.dailycommit.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

internal const val LUCIDE_VIEWBOX_SIZE = 24f
internal const val LUCIDE_STROKE_WIDTH = 1.85f

internal fun lucideIcon(
    name: String,
    vararg paths: String,
): ImageVector =
    ImageVector
        .Builder(
            name = name,
            defaultWidth = LUCIDE_VIEWBOX_SIZE.dp,
            defaultHeight = LUCIDE_VIEWBOX_SIZE.dp,
            viewportWidth = LUCIDE_VIEWBOX_SIZE,
            viewportHeight = LUCIDE_VIEWBOX_SIZE,
        ).apply {
            val stroke = SolidColor(Color.Black)
            for (pathData in paths) {
                addPath(
                    pathData = PathParser().parsePathString(pathData).toNodes(),
                    stroke = stroke,
                    strokeLineWidth = LUCIDE_STROKE_WIDTH,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
