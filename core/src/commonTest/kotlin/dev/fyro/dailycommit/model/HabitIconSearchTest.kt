package dev.fyro.dailycommit.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HabitIconSearchTest {
    private val englishNames =
        HabitIcon.entries.associateWith { it.lucideName.replace('-', ' ') } + (HabitIcon.DROPLET to "Water")
    private val englishCategories = HabitIconCategory.entries.associateWith { it.name.lowercase() }
    private val english = HabitIconSearch(englishNames, englishCategories)
    private val polish =
        HabitIconSearch(
            names = englishNames + mapOf(HabitIcon.DROPLET to "Kropla", HabitIcon.BED to "Łóżko"),
            categoryNames = englishCategories + (HabitIconCategory.FOOD to "Jedzenie i picie"),
        )

    @Test
    fun searchFindsNamesKeywordsAndCategories() {
        assertEquals(HabitIcon.DROPLET, english.search("water").first())
        assertEquals(HabitIcon.DUMBBELL, english.search("gym").first())
        assertTrue(english.search("run").contains(HabitIcon.FOOTPRINTS))
        assertTrue(english.search("git-branch").contains(HabitIcon.GIT_BRANCH))
        assertEquals(HabitIcon.entries, english.search("   "))
        assertTrue(english.search("health").containsAll(HabitIcon.byCategory(HabitIconCategory.HEALTH)))
        assertEquals(emptyList(), english.search("xyzzy"))
    }

    @Test
    fun suggestForNameMatchesHabitNamesAndIgnoresNoise() {
        assertEquals(HabitIcon.FOOTPRINTS, english.suggestForName("Morning run"))
        assertEquals(HabitIcon.DUMBBELL, english.suggestForName("Go to gym"))
        assertEquals(HabitIcon.DROPLET, english.suggestForName("Drink 8 glasses of water"))
        assertEquals(HabitIcon.BOOK_OPEN, english.suggestForName("Read 20 pages"))
        assertEquals(HabitIcon.NOTEBOOK_PEN, english.suggestForName("Daily journal"))
        assertEquals(HabitIcon.BRAIN, english.suggestForName("Meditate 10 min"))
        assertEquals(HabitIcon.DOG, english.suggestForName("Walk the dog"))
        assertEquals(HabitIcon.SPARKLES, english.suggestForName("Clean kitchen"))
        assertEquals(HabitIcon.PHONE, english.suggestForName("Call mom"))
        assertEquals(HabitIcon.LANGUAGES, english.suggestForName("Learn Spanish"))
        assertEquals(HabitIcon.MUSIC, english.suggestForName("Practice guitar"))
        assertEquals(HabitIcon.WINE, english.suggestForName("No alcohol"))
        assertEquals(HabitIcon.SPROUT, english.suggestForName("Water plants"))
        assertEquals(HabitIcon.SHOWER_HEAD, english.suggestForName("Cold shower"))

        assertNull(english.suggestForName(""))
        assertNull(english.suggestForName("   "))
        assertNull(english.suggestForName("a"))
        assertNull(english.suggestForName("My habit"))
    }

    @Test
    fun translatedNamesAndEnglishKeywordsBothFindIcons() {
        assertEquals(listOf(HabitIcon.DROPLET), polish.search("kropla"))
        assertEquals(HabitIcon.DUMBBELL, polish.search("gym").first())
        assertEquals(HabitIcon.byCategory(HabitIconCategory.FOOD), polish.search("jedzenie"))

        assertEquals(HabitIcon.BED, polish.suggestForName("Pościel łóżko"))
        assertEquals(HabitIcon.FOOTPRINTS, polish.suggestForName("Morning run"))
    }
}
