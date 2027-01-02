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

    val Lock: ImageVector by lazy {
        lucideIcon(
            "lock",
            "M5 11h14a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2z",
            "M7 11V7a5 5 0 0 1 10 0v4",
        )
    }

    val Timer: ImageVector by lazy {
        lucideIcon(
            "timer",
            "M10 2h4",
            "M12 14l3-3",
            "M4 14a8 8 0 1 0 16 0a8 8 0 1 0 -16 0",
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

    val Settings: ImageVector by lazy {
        lucideIcon(
            "settings",
            "M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73" +
                "l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73" +
                "l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44" +
                "a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39" +
                "a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73" +
                "l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z",
            "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
        )
    }

    val Upload: ImageVector by lazy {
        lucideIcon(
            "upload",
            "M12 3v12",
            "m17 8-5-5-5 5",
            "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4",
        )
    }

    val Download: ImageVector by lazy {
        lucideIcon(
            "download",
            "M12 15V3",
            "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4",
            "m7 10 5 5 5-5",
        )
    }

    val Info: ImageVector by lazy {
        lucideIcon(
            "info",
            "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
            "M12 16v-4",
            "M12 8h.01",
        )
    }

    val FileText: ImageVector by lazy {
        lucideIcon(
            "file-text",
            "M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z",
            "M14 2v6h6",
            "M16 13H8",
            "M16 17H8",
        )
    }

    val User: ImageVector by lazy {
        lucideIcon(
            "user",
            "M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2",
            "M8 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0",
        )
    }

    val Globe: ImageVector by lazy {
        lucideIcon(
            "globe",
            "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
            "M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20",
            "M2 12h20",
        )
    }

    val Code: ImageVector by lazy {
        lucideIcon(
            "code",
            "m16 18 6-6-6-6",
            "m8 6-6 6 6 6",
        )
    }

    val Refresh: ImageVector by lazy {
        lucideIcon(
            "refresh-cw",
            "M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8",
            "M21 3v5h-5",
            "M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16",
            "M8 16H3v5",
        )
    }

    val ArrowUpRight: ImageVector by lazy {
        lucideIcon(
            "arrow-up-right",
            "M7 7h10v10",
            "M7 17 17 7",
        )
    }

    val Bell: ImageVector by lazy {
        lucideIcon(
            "bell",
            "M10.268 21a2 2 0 0 0 3.464 0",
            "M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8" +
                "c0 4.499-1.411 5.956-2.738 7.326",
        )
    }

    val BellOff: ImageVector by lazy {
        lucideIcon(
            "bell-off",
            "M10.268 21a2 2 0 0 0 3.464 0",
            "M17 17H4a1 1 0 0 1-.74-1.673C4.59 13.956 6 12.499 6 8a6 6 0 0 1 .258-1.742",
            "m2 2 20 20",
            "M8.668 3.01A6 6 0 0 1 18 8c0 2.687.77 4.653 1.707 6.05",
        )
    }

    val Edit: ImageVector
        get() = HabitIcon.PENCIL.toImageVector()
}
