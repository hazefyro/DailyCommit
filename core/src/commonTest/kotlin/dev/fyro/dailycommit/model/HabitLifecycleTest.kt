package dev.fyro.dailycommit.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Instant

class HabitLifecycleTest {
    private val t0 = Instant.parse("2026-12-20T08:00:00Z")
    private val t1 = Instant.parse("2026-12-20T09:00:00Z")
    private val t2 = Instant.parse("2026-12-20T10:00:00Z")
    private val t3 = Instant.parse("2026-12-20T11:00:00Z")

    @Test
    fun archiveAndUnarchiveTransitionsUpdateStateAndTimestamp() {
        val active = Habit(name = "Morning run", createdAt = t0)
        assertTrue(active.isActive)
        assertFalse(active.isArchived)
        assertFalse(active.isDeleted)

        val archived = active.archive(t1)
        assertFalse(archived.isActive)
        assertTrue(archived.isArchived)
        assertEquals(t1, archived.archivedAt)
        assertEquals(t1, archived.updatedAt)

        // Archiving an already archived habit is a no-op
        assertEquals(archived, archived.archive(t2))

        val restored = archived.unarchive(t2)
        assertTrue(restored.isActive)
        assertFalse(restored.isArchived)
        assertNull(restored.archivedAt)
        assertEquals(t2, restored.updatedAt)

        // Unarchiving an active habit is a no-op
        assertEquals(restored, restored.unarchive(t3))
    }

    @Test
    fun deleteTakesPrecedenceOverArchiveAndBlocksEdit() {
        val archived = Habit(name = "Read", createdAt = t0).archive(t1)
        val deleted = archived.delete(t2)

        assertTrue(deleted.isDeleted)
        assertFalse(deleted.isArchived)
        assertFalse(deleted.isActive)
        assertEquals(t2, deleted.deletedAt)
        assertEquals(t2, deleted.updatedAt)

        // Archive, unarchive, and repeat delete are no-ops on deleted habits
        assertEquals(deleted, deleted.archive(t3))
        assertEquals(deleted, deleted.unarchive(t3))
        assertEquals(deleted, deleted.delete(t3))

        assertFailsWith<IllegalArgumentException> {
            deleted.edit(name = "Renamed", at = t3)
        }
    }

    @Test
    fun changesAreLaterThanTheReplacedVersionWhenTheClockIsBehind() {
        val active = Habit(name = "Read", createdAt = t0, updatedAt = t3)
        val archived = active.archive(t1)

        val changes = listOf(active.edit(name = "Write", at = t1), archived, archived.unarchive(t1), active.delete(t1))

        assertEquals(listOf(1, 1, 2, 1).map { t3 + it.nanoseconds }, changes.map { it.updatedAt })
        assertEquals(t1, archived.archivedAt)
    }

    @Test
    fun replacingKeepsDeletedHabitsAndIsAlwaysLater() {
        val habit = Habit(name = "Read", createdAt = t0)
        val edited = habit.edit(name = "Write", at = t1)
        val deleted = habit.delete(t0)

        assertEquals(habit, habit.replacing(null))
        assertEquals(habit, habit.replacing(habit))
        assertEquals(edited, edited.replacing(habit))
        assertEquals(edited.copy(updatedAt = t2 + 1.nanoseconds), edited.replacing(habit.archive(t2)))
        assertEquals(deleted, edited.replacing(deleted))
    }

    @Test
    fun editUpdatesMutableFieldsAndPreservesTypeAndIdentity() {
        val habit =
            Habit(
                name = "Morning run",
                type = HabitType.MEASURABLE,
                targetValue = Fixed.of(5),
                unit = "km",
                description = "Run before work",
                icon = HabitIcon.ACTIVITY,
                color = HabitColor.TANGERINE,
                createdAt = t0,
            )

        val edited =
            habit.edit(
                name = "  Evening run  ",
                description = "   ",
                targetValue = Fixed.parse("7.5"),
                unit = " km ",
                icon = HabitIcon.FOOTPRINTS,
                color = HabitColor.BLUE,
                sortOrder = 3,
                at = t1,
            )

        assertEquals(habit.id, edited.id)
        assertEquals(HabitType.MEASURABLE, edited.type)
        assertEquals("Evening run", edited.name)
        assertNull(edited.description)
        assertEquals(Fixed.parse("7.5"), edited.targetValue)
        assertEquals("km", edited.unit)
        assertEquals(HabitIcon.FOOTPRINTS, edited.icon)
        assertEquals(HabitColor.BLUE, edited.color)
        assertEquals(3, edited.sortOrder)
        assertEquals(t1, edited.updatedAt)
    }

    @Test
    fun activeAndArchivedFiltersOrderAndExcludeDeleted() {
        val second = Habit(name = "Second", sortOrder = 2, createdAt = t0)
        val first = Habit(name = "First", sortOrder = 1, createdAt = t1)
        val archivedEarlier = Habit(name = "Old archived", createdAt = t0).archive(t1)
        val archivedLater = Habit(name = "New archived", createdAt = t0).archive(t2)
        val deleted = Habit(name = "Deleted", createdAt = t0).archive(t1).delete(t2)

        val all = listOf(second, archivedEarlier, deleted, first, archivedLater)

        assertEquals(listOf(first, second), all.activeHabits())
        assertEquals(listOf(archivedLater, archivedEarlier), all.archivedHabits())
    }

    @Test
    fun legacyIconAndColorKeysRemainStable() {
        val legacyColors =
            listOf(
                "CORAL",
                "TANGERINE",
                "AMBER",
                "LIME",
                "EMERALD",
                "TEAL",
                "SKY",
                "BLUE",
                "TERRACOTTA",
                "SAND",
                "ROSE",
                "ORCHID",
                "VIOLET",
                "LAVENDER",
                "INDIGO",
                "SLATE",
            )
        legacyColors.forEach { key -> assertEquals(key, HabitColor.valueOf(key).name) }

        val legacyIcons =
            listOf(
                "TERMINAL",
                "GIT_BRANCH",
                "BOOK_OPEN",
                "PENCIL",
                "LANGUAGES",
                "GRADUATION_CAP",
                "ACTIVITY",
                "DUMBBELL",
                "BIKE",
                "FOOTPRINTS",
                "TIMER",
                "HEART_PULSE",
                "DROPLET",
                "COFFEE",
                "APPLE",
                "SALAD",
                "PILL",
                "MOON",
                "BRAIN",
                "HEADPHONES",
                "MUSIC",
                "CAMERA",
                "WALLET",
                "LEAF",
            )
        legacyIcons.forEach { key -> assertEquals(key, HabitIcon.valueOf(key).name) }
    }

    @Test
    fun iconAndColorEnumsExposeExpectedCatalogAndSearch() {
        assertEquals(24, HabitColor.entries.size)
        assertEquals("Tangerine", HabitColor.TANGERINE.displayName)
        assertEquals("Sage", HabitColor.SAGE.displayName)

        assertEquals(100, HabitIcon.entries.size)
        assertEquals(24, HabitIcon.popular().size)
        for (category in HabitIconCategory.entries) {
            assertTrue(HabitIcon.byCategory(category).isNotEmpty(), "Category $category must not be empty")
        }

        val displayNames = HabitIcon.entries.map { it.displayName.trim().lowercase() }
        assertTrue(displayNames.all { it.isNotEmpty() }, "Every icon must have a screen-reader name")
        assertEquals(HabitIcon.entries.size, displayNames.toSet().size, "No two icons may share a display name")
        assertEquals(
            HabitIcon.entries.size,
            HabitIcon.entries
                .map { it.lucideName }
                .toSet()
                .size,
            "No two icons may share a Lucide name",
        )

        assertTrue(HabitIcon.byCategory(HabitIconCategory.FOCUS).contains(HabitIcon.TERMINAL))
        assertTrue(HabitIcon.byCategory(HabitIconCategory.HEALTH).contains(HabitIcon.DROPLET))
        assertTrue(HabitIcon.byCategory(HabitIconCategory.FOOD).contains(HabitIcon.APPLE))
        assertTrue(HabitIcon.byCategory(HabitIconCategory.HOME).contains(HabitIcon.SPARKLES))
        assertTrue(HabitIcon.byCategory(HabitIconCategory.LIFE).contains(HabitIcon.LEAF))
        assertTrue(HabitIcon.byCategory(HabitIconCategory.SOCIAL).contains(HabitIcon.USERS))

        assertEquals(HabitIcon.DROPLET, HabitIcon.search("water").first())
        assertEquals(HabitIcon.DUMBBELL, HabitIcon.search("gym").first())
        assertTrue(HabitIcon.search("run").contains(HabitIcon.FOOTPRINTS))
        assertTrue(HabitIcon.search("git-branch").contains(HabitIcon.GIT_BRANCH))
        assertEquals(HabitIcon.entries, HabitIcon.search("   "))
    }

    @Test
    fun suggestForNameMatchesHabitNamesAndIgnoresNoise() {
        assertEquals(HabitIcon.FOOTPRINTS, HabitIcon.suggestForName("Morning run"))
        assertEquals(HabitIcon.DUMBBELL, HabitIcon.suggestForName("Go to gym"))
        assertEquals(HabitIcon.DROPLET, HabitIcon.suggestForName("Drink 8 glasses of water"))
        assertEquals(HabitIcon.BOOK_OPEN, HabitIcon.suggestForName("Read 20 pages"))
        assertEquals(HabitIcon.NOTEBOOK_PEN, HabitIcon.suggestForName("Daily journal"))
        assertEquals(HabitIcon.BRAIN, HabitIcon.suggestForName("Meditate 10 min"))
        assertEquals(HabitIcon.DOG, HabitIcon.suggestForName("Walk the dog"))
        assertEquals(HabitIcon.SPARKLES, HabitIcon.suggestForName("Clean kitchen"))
        assertEquals(HabitIcon.PHONE, HabitIcon.suggestForName("Call mom"))
        assertEquals(HabitIcon.LANGUAGES, HabitIcon.suggestForName("Learn Spanish"))
        assertEquals(HabitIcon.MUSIC, HabitIcon.suggestForName("Practice guitar"))
        assertEquals(HabitIcon.WINE, HabitIcon.suggestForName("No alcohol"))
        assertEquals(HabitIcon.SPROUT, HabitIcon.suggestForName("Water plants"))
        assertEquals(HabitIcon.SHOWER_HEAD, HabitIcon.suggestForName("Cold shower"))

        assertNull(HabitIcon.suggestForName(""))
        assertNull(HabitIcon.suggestForName("   "))
        assertNull(HabitIcon.suggestForName("a"))
        assertNull(HabitIcon.suggestForName("My habit"))
    }
}
