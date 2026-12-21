package dev.fyro.dailycommit.components

import androidx.compose.ui.graphics.vector.ImageVector
import dev.fyro.dailycommit.model.HabitIcon

private val HABIT_ICON_PATHS: Map<HabitIcon, List<String>> =
    mapOf(
        HabitIcon.TERMINAL to
            listOf(
                "M12 19h8",
                "m4 17 6-6-6-6",
            ),
        HabitIcon.GIT_BRANCH to
            listOf(
                "M15 6a9 9 0 0 0-9 9V3",
                "M15 6a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
                "M3 18a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
            ),
        HabitIcon.BOOK_OPEN to
            listOf(
                "M12 5v16",
                "M20.001 19A2 2 0 0 0 22 17V5a2 2 0 0 0-1.999-2L16 3.002A5 5 0 0 0 12 5a5 5 0 0 0-4-2H4a2 2 0 0" +
                    " 0-2 2v12a2 2 0 0 0 1.999 2H8a5 5 0 0 1 4 2 5 5 0 0 1 4-2z",
            ),
        HabitIcon.PENCIL to
            listOf(
                "M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622" +
                    "l4.353-1.32a2 2 0 0 0 .83-.497z",
                "m15 5 4 4",
            ),
        HabitIcon.LANGUAGES to
            listOf(
                "m5 8 6 6",
                "m4 14 6-6 2-3",
                "M2 5h12",
                "M7 2h1",
                "m22 22-5-10-5 10",
                "M14 18h6",
            ),
        HabitIcon.GRADUATION_CAP to
            listOf(
                "M21.42 10.922a1 1 0 0 0-.019-1.838L12.83 5.18a2 2 0 0 0-1.66 0L2.6 9.08a1 1 0 0 0 0 1.832l8.57" +
                    " 3.908a2 2 0 0 0 1.66 0z",
                "M22 10v6",
                "M6 12.5V16a6 3 0 0 0 12 0v-3.5",
            ),
        HabitIcon.ACTIVITY to
            listOf(
                "M22 12h-2.48a2 2 0 0 0-1.93 1.46l-2.35 8.36a.25.25 0 0 1-.48 0L9.24 2.18a.25.25 0 0 0-.48 0l-2.35" +
                    " 8.36A2 2 0 0 1 4.49 12H2",
            ),
        HabitIcon.DUMBBELL to
            listOf(
                "M17.596 12.768a2 2 0 1 0 2.829-2.829l-1.768-1.767a2 2 0 0 0 2.828-2.829l-2.828-2.828a2 2 0 0 0-2.829" +
                    " 2.828l-1.767-1.768a2 2 0 1 0-2.829 2.829z",
                "m2.5 21.5 1.4-1.4",
                "m20.1 3.9 1.4-1.4",
                "M5.343 21.485a2 2 0 1 0 2.829-2.828l1.767 1.768a2 2 0 1 0 2.829-2.829l-6.364-6.364a2 2 0 1 0-2.829" +
                    " 2.829l1.768 1.767a2 2 0 0 0-2.828 2.829z",
                "m9.6 14.4 4.8-4.8",
            ),
        HabitIcon.BIKE to
            listOf(
                "M15 17.5a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0",
                "M2 17.5a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0",
                "M14 5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0",
                "M12 17.5V14l-3-3 4-3 2 3h2",
            ),
        HabitIcon.FOOTPRINTS to
            listOf(
                "M4 16v-2.38C4 11.5 2.97 10.5 3 8c.03-2.72 1.49-6 4.5-6C9.37 2 10 3.8 10 5.5c0 3.11-2 5.66-2 8.68" +
                    "V16a2 2 0 1 1-4 0",
                "M20 20v-2.38c0-2.12 1.03-3.12 1-5.62-.03-2.72-1.49-6-4.5-6C14.63 6 14 7.8 14 9.5c0 3.11 2 5.66" +
                    " 2 8.68V20a2 2 0 1 0 4 0",
                "M16 17h4",
                "M4 13h4",
            ),
        HabitIcon.TIMER to
            listOf(
                "M10 2L14 2",
                "M12 14L15 11",
                "M4 14a8 8 0 1 0 16 0a8 8 0 1 0 -16 0",
            ),
        HabitIcon.HEART_PULSE to
            listOf(
                "M2 9.5a5.5 5.5 0 0 1 9.591-3.676.56.56 0 0 0 .818 0A5.49 5.49 0 0 1 22 9.5c0 2.29-1.5 4-3 5.5l-5.492" +
                    " 5.313a2 2 0 0 1-3 .019L5 15c-1.5-1.5-3-3.2-3-5.5",
                "M3.22 13H9.5l.5-1 2 4.5 2-7 1.5 3.5h5.27",
            ),
        HabitIcon.DROPLET to
            listOf(
                "M12 22a7 7 0 0 0 7-7c0-2-1-3.9-3-5.5s-3.5-4-4-6.5c-.5 2.5-2 4.9-4 6.5S5 13 5 15a7 7 0 0 0 7 7",
            ),
        HabitIcon.COFFEE to
            listOf(
                "M10 2v2",
                "M14 2v2",
                "M16 8a1 1 0 0 1 1 1v8a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4V9a1 1 0 0 1 1-1h14a4 4 0 1 1 0 8h-1",
                "M6 2v2",
            ),
        HabitIcon.APPLE to
            listOf(
                "M12 6.528V3a1 1 0 0 1 1-1",
                "M18.237 21A15 15 0 0 0 22 11a6 6 0 0 0-10-4.472A6 6 0 0 0 2 11a15.1 15.1 0 0 0 3.763 10 3 3 0 0" +
                    " 0 3.648.648 5.5 5.5 0 0 1 5.178 0A3 3 0 0 0 18.237 21",
            ),
        HabitIcon.SALAD to
            listOf(
                "M19.496 12a2.5 2.5 0 0 0 .399-2.214A2 2 0 0 0 20.32 6.5 2 2 0 0 0 19 3a2 2 0 0 0-1.5.68 2 2 0 0" +
                    " 0-3.287.424 2.5 2.5 0 0 0-3.189 2.06A3 3 0 0 0 12 12l4-4",
                "M4 12a1 1 0 0 0-.99 1.133A9 9 0 0 0 12 21a9 9 0 0 0 8.99-7.867A1 1 0 0 0 20 12z",
                "M7 21h10",
                "M9.85 6.907A3.5 3.5 0 0 0 5.05 12",
            ),
        HabitIcon.PILL to
            listOf(
                "m10.5 20.5 10-10a4.95 4.95 0 1 0-7-7l-10 10a4.95 4.95 0 1 0 7 7",
                "m8.5 8.5 7 7",
            ),
        HabitIcon.MOON to
            listOf(
                "M20.985 12.486a9 9 0 1 1-9.473-9.472c.405-.022.617.46.402.803a6 6 0 0 0 8.268 8.268" +
                    "c.344-.215.825-.004.803.401",
            ),
        HabitIcon.BRAIN to
            listOf(
                "M12 18V5",
                "M15 13a4.17 4.17 0 0 1-3-4 4.17 4.17 0 0 1-3 4",
                "M17.707 6.294A3 3 0 1 0 12 5a3 3 0 1 0-5.707 1.294",
                "M17.996 5.125a4 4 0 0 1 2.526 5.77",
                "M18 18a4 4 0 0 0 2-7.465",
                "M19.967 17.482a4 4 0 1 1-7.967.517 4 4 0 1 1-7.967-.517",
                "M6 18a4 4 0 0 1-2-7.465",
                "M6.004 5.125a4 4 0 0 0-2.526 5.77",
            ),
        HabitIcon.HEADPHONES to
            listOf(
                "M3 14h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a9 9 0 0 1 18 0v7a2 2 0 0 1-2 2h-1a2 2" +
                    " 0 0 1-2-2v-3a2 2 0 0 1 2-2h3",
            ),
        HabitIcon.MUSIC to
            listOf(
                "M9 18V5l12-2v13",
                "M3 18a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
                "M15 16a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
            ),
        HabitIcon.CAMERA to
            listOf(
                "M13.997 4a2 2 0 0 1 1.76 1.05l.486.9A2 2 0 0 0 18.003 7H20a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H4a2 2" +
                    " 0 0 1-2-2V9a2 2 0 0 1 2-2h1.997a2 2 0 0 0 1.759-1.048l.489-.904A2 2 0 0 1 10.004 4z",
                "M9 13a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
            ),
        HabitIcon.WALLET to
            listOf(
                "M19 7V4a1 1 0 0 0-1-1H5a2 2 0 0 0 0 4h15a1 1 0 0 1 1 1v4h-3a2 2 0 0 0 0 4h3a1 1 0 0 0 1-1v-2a1" +
                    " 1 0 0 0-1-1",
                "M3 5v14a2 2 0 0 0 2 2h15a1 1 0 0 0 1-1v-4",
            ),
        HabitIcon.LEAF to
            listOf(
                "M11 20a10 10 0 0 0 10-10 25.9 25.9 0 0 0-1.04-7.281 1 1 0 0 0-1.755-.325C15.833 5.5 13 5.5 9.8" +
                    " 6.1A7 7 0 0 0 11 20",
                "M2 21a5 5 0 0 1 2.911-4.544C7.613 15.212 8.351 15.24 11 13",
            ),
    )

private val habitIconCache: Map<HabitIcon, ImageVector> by lazy {
    HabitIcon.entries.associateWith { icon ->
        val paths = HABIT_ICON_PATHS.getValue(icon)
        lucideIcon(icon.lucideName, *paths.toTypedArray())
    }
}

/**
 * Resolves a [HabitIcon] token to its Lucide [ImageVector].
 */
fun HabitIcon.toImageVector(): ImageVector = habitIconCache.getValue(this)
