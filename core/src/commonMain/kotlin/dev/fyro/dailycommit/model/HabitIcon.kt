package dev.fyro.dailycommit.model

import kotlinx.serialization.Serializable

@Serializable
enum class HabitIconCategory(
    val displayName: String,
) {
    FOCUS("Focus"),
    HEALTH("Health"),
    LIFE("Life"),
}

/**
 * Supported habit icons backed by Lucide icon names.
 */
@Serializable
enum class HabitIcon(
    val lucideName: String,
    val displayName: String,
    val category: HabitIconCategory,
    val isPopular: Boolean = true,
) {
    TERMINAL("terminal", "Terminal", HabitIconCategory.FOCUS),
    GIT_BRANCH("git-branch", "Git Branch", HabitIconCategory.FOCUS),
    BOOK_OPEN("book-open", "Reading", HabitIconCategory.FOCUS),
    PENCIL("pencil", "Writing", HabitIconCategory.FOCUS),
    LANGUAGES("languages", "Languages", HabitIconCategory.FOCUS),
    GRADUATION_CAP("graduation-cap", "Study", HabitIconCategory.FOCUS),
    ACTIVITY("activity", "Activity", HabitIconCategory.HEALTH),
    DUMBBELL("dumbbell", "Workout", HabitIconCategory.HEALTH),
    BIKE("bike", "Cycling", HabitIconCategory.HEALTH),
    FOOTPRINTS("footprints", "Walking", HabitIconCategory.HEALTH),
    TIMER("timer", "Timer", HabitIconCategory.HEALTH),
    HEART_PULSE("heart-pulse", "Cardio", HabitIconCategory.HEALTH),
    DROPLET("droplet", "Water", HabitIconCategory.HEALTH),
    COFFEE("coffee", "Coffee", HabitIconCategory.HEALTH),
    APPLE("apple", "Fruit", HabitIconCategory.HEALTH),
    SALAD("salad", "Nutrition", HabitIconCategory.HEALTH),
    PILL("pill", "Supplements", HabitIconCategory.HEALTH),
    MOON("moon", "Sleep", HabitIconCategory.HEALTH),
    BRAIN("brain", "Mindfulness", HabitIconCategory.LIFE),
    HEADPHONES("headphones", "Audio", HabitIconCategory.LIFE),
    MUSIC("music", "Music", HabitIconCategory.LIFE),
    CAMERA("camera", "Photography", HabitIconCategory.LIFE),
    WALLET("wallet", "Finance", HabitIconCategory.LIFE),
    LEAF("leaf", "Nature", HabitIconCategory.LIFE),
    ;

    companion object {
        fun popular(): List<HabitIcon> = entries.filter { it.isPopular }

        fun byCategory(category: HabitIconCategory): List<HabitIcon> = entries.filter { it.category == category }

        fun search(query: String): List<HabitIcon> {
            val normalized = query.trim().lowercase()
            if (normalized.isEmpty()) return entries
            return entries.filter { icon ->
                icon.displayName.lowercase().contains(normalized) ||
                    icon.lucideName.contains(normalized) ||
                    icon.category.displayName
                        .lowercase()
                        .contains(normalized)
            }
        }
    }
}
