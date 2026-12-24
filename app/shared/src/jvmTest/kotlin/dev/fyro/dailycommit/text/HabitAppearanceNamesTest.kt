package dev.fyro.dailycommit.text

import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitIconCategory
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HabitAppearanceNamesTest {
    @Test
    fun everyIconCategoryAndColorHasItsOwnName() {
        val groups =
            listOf(
                HabitIcon.entries.map { it.label },
                HabitIconCategory.entries.map { it.label },
                HabitColor.entries.map { it.label },
            )
        for (labels in groups) {
            val names = labels.map { uiText(it).read().lowercase() }
            assertEquals(names, names.filter(String::isNotBlank).distinct())
        }
    }

    @Test
    fun iconSearchKnowsTheNames() {
        val search = runBlocking { loadHabitIconSearch(getSystemResourceEnvironment()) }

        assertEquals(HabitIcon.DROPLET, search.search("water").first())
        assertEquals(HabitIcon.DROPLET, search.suggestForName("Drink 8 glasses of water"))
        assertTrue(search.search("home").containsAll(HabitIcon.byCategory(HabitIconCategory.HOME)))
    }
}
