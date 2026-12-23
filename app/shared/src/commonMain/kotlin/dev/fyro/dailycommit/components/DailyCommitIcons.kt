package dev.fyro.dailycommit.components

import androidx.compose.ui.graphics.vector.ImageVector
import dev.fyro.dailycommit.model.HabitIcon

/**
 * Shared Lucide action and navigation icons used across DailyCommit screens.
 */
object DailyCommitIcons {
    val Check: ImageVector by lazy {
        lucideIcon(
            "check",
            "M20 6 9 17l-5-5",
        )
    }

    val Plus: ImageVector by lazy {
        lucideIcon(
            "plus",
            "M5 12h14",
            "M12 5v14",
        )
    }

    val Minus: ImageVector by lazy {
        lucideIcon(
            "minus",
            "M5 12h14",
        )
    }

    val Close: ImageVector by lazy {
        lucideIcon(
            "x",
            "M18 6 6 18",
            "m6 6 12 12",
        )
    }

    val Search: ImageVector by lazy {
        lucideIcon(
            "search",
            "m21 21-4.34-4.34",
            "M3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0",
        )
    }

    val ChevronLeft: ImageVector by lazy {
        lucideIcon(
            "chevron-left",
            "m15 18-6-6 6-6",
        )
    }

    val ChevronRight: ImageVector by lazy {
        lucideIcon(
            "chevron-right",
            "m9 18 6-6-6-6",
        )
    }

    val ArrowLeft: ImageVector by lazy {
        lucideIcon(
            "arrow-left",
            "m12 19-7-7 7-7",
            "M19 12H5",
        )
    }

    val Archive: ImageVector by lazy {
        lucideIcon(
            "archive",
            "M3 3h18a1 1 0 0 1 1 1v3a1 1 0 0 1 -1 1h-18a1 1 0 0 1 -1 -1v-3a1 1 0 0 1 1 -1z",
            "M4 8v11a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8",
            "M10 12h4",
        )
    }

    val Trash: ImageVector by lazy {
        lucideIcon(
            "trash-2",
            "M3 6h18",
            "M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6",
            "M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2",
            "M10 11L10 17",
            "M14 11L14 17",
        )
    }

    val Sun: ImageVector by lazy {
        lucideIcon(
            "sun",
            "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0",
            "M12 2v2",
            "M12 20v2",
            "m4.93 4.93 1.41 1.41",
            "m17.66 17.66 1.41 1.41",
            "M2 12h2",
            "M20 12h2",
            "m6.34 17.66-1.41 1.41",
            "m19.07 4.93-1.41 1.41",
        )
    }

    val Flame: ImageVector by lazy {
        lucideIcon(
            "flame",
            "M12 3q1 4 4 6.5t3 5.5a1 1 0 0 1-14 0 5 5 0 0 1 1-3 1 1 0 0 0 5 0c0-2-1.5-3-1.5-5q0-2 2.5-4",
        )
    }

    val Trophy: ImageVector by lazy {
        lucideIcon(
            "trophy",
            "M10 14.66V17a1 1 0 0 1-1 1 2 2 0 0 0-2 2v2",
            "M14 14.66V17a1 1 0 0 0 1 1 2 2 0 0 1 2 2v2",
            "M17.916 10H19.5A2.5 2.5 0 0 0 22 7.5V5a1 1 0 0 0-1-1h-3",
            "M4 22h16",
            "M6 9a6 6 0 0 0 12 0V3a1 1 0 0 0-1-1H7a1 1 0 0 0-1 1z",
            "M6.084 10H4.5A2.5 2.5 0 0 1 2 7.5V5a1 1 0 0 1 1-1h3",
        )
    }

    val CalendarCheck: ImageVector by lazy {
        lucideIcon(
            "calendar-check",
            "M8 2v4",
            "M16 2v4",
            "M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z",
            "M3 10h18",
            "m9 16 2 2 4-4",
        )
    }

    val GalleryVertical: ImageVector by lazy {
        lucideIcon(
            "gallery-vertical",
            "M3 2h18",
            "M5 6h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2z",
            "M3 22h18",
        )
    }

    val Calendar: ImageVector by lazy {
        lucideIcon(
            "calendar",
            "M8 2v4",
            "M16 2v4",
            "M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z",
            "M3 10h18",
        )
    }

    val Rows3: ImageVector by lazy {
        lucideIcon(
            "rows-3",
            "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z",
            "M21 9H3",
            "M21 15H3",
        )
    }

    val Edit: ImageVector
        get() = HabitIcon.PENCIL.toImageVector()

    val Moon: ImageVector
        get() = HabitIcon.MOON.toImageVector()
}
