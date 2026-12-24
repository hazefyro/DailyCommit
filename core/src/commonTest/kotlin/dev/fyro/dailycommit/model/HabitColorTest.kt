package dev.fyro.dailycommit.model

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class HabitColorTest {
    private val random = Random(90)

    private fun habitsWith(colors: List<HabitColor>) = colors.map { Habit(name = it.displayName, color = it) }

    private fun List<Habit>.pickedColors() = List(1_000) { colorForNewHabit(random) }.toSet()

    @Test
    fun picksAnyColorForTheFirstHabit() {
        assertEquals(HabitColor.entries.toSet(), emptyList<Habit>().pickedColors())
    }

    @Test
    fun picksOnlyColorsThatNoActiveHabitUses() {
        val used = listOf(HabitColor.EMERALD, HabitColor.CORAL, HabitColor.CORAL)

        assertEquals(HabitColor.entries.toSet() - used.toSet(), habitsWith(used).pickedColors())
        assertEquals(setOf(HabitColor.SKY), habitsWith(HabitColor.entries - HabitColor.SKY).pickedColors())
    }

    @Test
    fun picksAnyColorWhenAllAreInUse() {
        assertEquals(HabitColor.entries.toSet(), habitsWith(HabitColor.entries).pickedColors())
    }

    @Test
    fun colorsOfArchivedAndDeletedHabitsAreFree() {
        val habits =
            habitsWith(HabitColor.entries).map { habit ->
                when (habit.color) {
                    HabitColor.SKY -> habit.archive()
                    HabitColor.ROSE -> habit.delete()
                    else -> habit
                }
            }

        assertEquals(setOf(HabitColor.SKY, HabitColor.ROSE), habits.pickedColors())
    }
}
