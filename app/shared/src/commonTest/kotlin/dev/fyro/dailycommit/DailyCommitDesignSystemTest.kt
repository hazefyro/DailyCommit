package dev.fyro.dailycommit

import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.components.LUCIDE_STROKE_WIDTH
import dev.fyro.dailycommit.components.LUCIDE_VIEWBOX_SIZE
import dev.fyro.dailycommit.components.defaultActionContentDescription
import dev.fyro.dailycommit.components.defaultActionLabel
import dev.fyro.dailycommit.components.toImageVector
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DailyCommitDesignSystemTest {
    @Test
    fun allHabitIconsProduceValidLucideVectors() {
        val seenNames = mutableSetOf<String>()
        val seenDisplayNames = mutableSetOf<String>()
        for (icon in HabitIcon.entries) {
            val vector = icon.toImageVector()
            assertEquals(icon.lucideName, vector.name)
            assertTrue(seenNames.add(vector.name), "Duplicate icon name ${vector.name}")
            assertTrue(icon.displayName.isNotBlank(), "Blank displayName for ${icon.name}")
            assertTrue(
                seenDisplayNames.add(icon.displayName.trim().lowercase()),
                "Duplicate displayName ${icon.displayName}",
            )
            assertEquals(LUCIDE_VIEWBOX_SIZE.dp, vector.defaultWidth)
            assertEquals(LUCIDE_VIEWBOX_SIZE.dp, vector.defaultHeight)
            assertEquals(LUCIDE_VIEWBOX_SIZE, vector.viewportWidth)
            assertEquals(LUCIDE_VIEWBOX_SIZE, vector.viewportHeight)
            assertTrue(vector.root.size > 0, "Icon ${icon.lucideName} has no vector paths")
            for (i in 0 until vector.root.size) {
                val node = vector.root[i]
                assertTrue(node is VectorPath, "Expected VectorPath in ${icon.lucideName}")
                assertEquals(LUCIDE_STROKE_WIDTH, node.strokeLineWidth)
                assertTrue(node.pathData.isNotEmpty(), "Empty pathData in ${icon.lucideName}")
            }
        }
    }

    @Test
    fun allActionIconsProduceValidLucideVectors() {
        val icons =
            listOf(
                DailyCommitIcons.Check,
                DailyCommitIcons.Plus,
                DailyCommitIcons.Minus,
                DailyCommitIcons.Close,
                DailyCommitIcons.Search,
                DailyCommitIcons.ChevronLeft,
                DailyCommitIcons.ChevronRight,
                DailyCommitIcons.ArrowLeft,
                DailyCommitIcons.Archive,
                DailyCommitIcons.Trash,
                DailyCommitIcons.Flame,
                DailyCommitIcons.Trophy,
                DailyCommitIcons.CalendarCheck,
                DailyCommitIcons.GalleryVertical,
                DailyCommitIcons.Calendar,
                DailyCommitIcons.Rows3,
                DailyCommitIcons.Settings,
                DailyCommitIcons.Info,
                DailyCommitIcons.FileText,
                DailyCommitIcons.Edit,
            )

        for (vector in icons) {
            assertEquals(LUCIDE_VIEWBOX_SIZE.dp, vector.defaultWidth)
            assertEquals(LUCIDE_VIEWBOX_SIZE.dp, vector.defaultHeight)
            assertEquals(LUCIDE_VIEWBOX_SIZE, vector.viewportWidth)
            assertEquals(LUCIDE_VIEWBOX_SIZE, vector.viewportHeight)
            assertTrue(vector.root.size > 0, "Action icon ${vector.name} has no vector paths")
            for (i in 0 until vector.root.size) {
                val node = vector.root[i]
                assertTrue(node is VectorPath, "Expected VectorPath in ${vector.name}")
                assertEquals(LUCIDE_STROKE_WIDTH, node.strokeLineWidth)
                assertTrue(node.pathData.isNotEmpty(), "Empty pathData in ${vector.name}")
            }
        }
    }

    @Test
    fun typographyScaleMatchesDesignTokensAndWideMode() {
        val scale = dailyCommitTypographyScale(sans = FontFamily.SansSerif, mono = FontFamily.Monospace)

        assertEquals(FontFamily.SansSerif, scale.pageTitle.fontFamily)
        assertEquals(FontWeight.Bold, scale.pageTitle.fontWeight)
        assertEquals(34.sp, scale.pageTitle.fontSize)
        assertEquals(40.sp, scale.pageTitle.lineHeight)
        assertEquals((-1.5).sp, scale.pageTitle.letterSpacing)

        assertEquals(42.sp, scale.pageTitleWide.fontSize)
        assertEquals(48.sp, scale.pageTitleWide.lineHeight)
        assertEquals((-1.9).sp, scale.pageTitleWide.letterSpacing)

        assertEquals(FontWeight.Medium, scale.option.fontWeight)
        assertEquals(15.sp, scale.option.fontSize)
        assertEquals(21.sp, scale.option.lineHeight)

        assertEquals(FontFamily.Monospace, scale.date.fontFamily)
        assertEquals(13.sp, scale.date.fontSize)
        assertEquals(22.sp, scale.date.lineHeight)
        assertEquals(FontFamily.Monospace, scale.progress.fontFamily)
        assertEquals(12.5.sp, scale.progress.fontSize)
        assertEquals(FontFamily.Monospace, scale.stat.fontFamily)
        assertEquals(FontWeight.SemiBold, scale.stat.fontWeight)
        assertEquals(19.sp, scale.stat.fontSize)
        assertEquals(FontFamily.Monospace, scale.amount.fontFamily)
        assertEquals(28.sp, scale.amount.fontSize)

        val phoneTypography = dailyCommitTypography(scale, wide = false)
        assertEquals(scale.pageTitle, phoneTypography.headlineLarge)
        assertEquals(scale.cardTitle, phoneTypography.titleMedium)
        assertEquals(scale.progress, phoneTypography.bodySmall)
        assertEquals(scale.action, phoneTypography.labelLarge)
        assertEquals(scale.date, phoneTypography.labelSmall)

        val wideTypography = dailyCommitTypography(scale, wide = true)
        assertEquals(scale.pageTitleWide, wideTypography.headlineLarge)
        assertEquals(scale.cardTitleWide, wideTypography.titleMedium)
        assertEquals(scale.progressWide, wideTypography.bodySmall)
        assertEquals(scale.actionWide, wideTypography.labelLarge)
        assertEquals(scale.dateWide, wideTypography.labelSmall)
    }

    @Test
    fun countQuickActionProvidesAccessibleIncrementNameWithoutOverridingCustomLabels() {
        assertEquals("1", defaultActionLabel(HabitType.COUNT, isDone = false))
        assertEquals("Done", defaultActionLabel(HabitType.COUNT, isDone = true))
        assertEquals(
            "Add 1",
            defaultActionContentDescription(HabitType.COUNT, commitButtonLabel = null, isDone = false),
        )
        assertEquals(
            "Done, open today's entry",
            defaultActionContentDescription(HabitType.COUNT, commitButtonLabel = null, isDone = true),
        )
        assertNull(defaultActionContentDescription(HabitType.COUNT, commitButtonLabel = "Add glass", isDone = false))
        assertNull(defaultActionContentDescription(HabitType.BOOLEAN, commitButtonLabel = null, isDone = false))
        assertNull(defaultActionContentDescription(HabitType.MEASURABLE, commitButtonLabel = null, isDone = false))
    }
}
