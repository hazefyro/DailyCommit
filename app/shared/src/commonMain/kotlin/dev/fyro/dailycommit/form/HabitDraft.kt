package dev.fyro.dailycommit.form

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitType
import kotlin.time.Instant

enum class FrequencyChoice {
    DAILY,
    WEEKLY,
    NONE,
}

/** Unsaved values of the habit form. Keeps the target as typed, so it can be invalid. */
@Immutable
data class HabitDraft(
    val name: String = "",
    val description: String = "",
    val type: HabitType = HabitType.BOOLEAN,
    val targetText: String = defaultTargetFor(HabitType.BOOLEAN),
    val unit: String = "",
    val frequencyChoice: FrequencyChoice = FrequencyChoice.DAILY,
    /** Kept while another frequency is selected, so switching back restores it. */
    val weeklyTimes: Int = DEFAULT_WEEKLY_TIMES,
    val icon: HabitIcon = HabitIcon.TERMINAL,
    val color: HabitColor = HabitColor.EMERALD,
) {
    val hasTarget: Boolean
        get() = type != HabitType.BOOLEAN

    val isNameValid: Boolean
        get() = name.isNotBlank()

    val isTargetValid: Boolean
        get() = !hasTarget || parsedTarget != null

    val isValid: Boolean
        get() = isNameValid && isTargetValid

    val canDecreaseTarget: Boolean
        get() = parsedTarget?.let { it > Fixed.ZERO } ?: false

    val frequency: HabitFrequency
        get() =
            when (frequencyChoice) {
                FrequencyChoice.DAILY -> HabitFrequency.Daily
                FrequencyChoice.WEEKLY -> HabitFrequency.Weekly(weeklyTimes)
                FrequencyChoice.NONE -> HabitFrequency.None
            }

    private val parsedTarget: Fixed?
        get() = Fixed.parseOrNull(targetText)?.takeIf { it >= Fixed.ZERO }

    fun withType(type: HabitType): HabitDraft =
        if (type == this.type) this else copy(type = type, targetText = defaultTargetFor(type))

    fun increaseTarget(): HabitDraft {
        val current = parsedTarget ?: Fixed.ZERO
        if (current > Fixed(Long.MAX_VALUE) - Fixed.ONE) return this
        return copy(targetText = (current + Fixed.ONE).toString())
    }

    fun decreaseTarget(): HabitDraft {
        val current = parsedTarget ?: return this
        return copy(targetText = maxOf(Fixed.ZERO, current - Fixed.ONE).toString())
    }

    /** Creates a new habit from a valid draft. */
    fun toHabit(): Habit {
        require(isValid) { "HabitDraft must be valid." }
        return Habit(
            name = name.trim(),
            description = description.trim().ifBlank { null },
            type = type,
            targetValue = if (hasTarget) requireNotNull(parsedTarget) else Fixed.ONE,
            unit = if (hasTarget) unit.trim().ifBlank { null } else null,
            frequency = frequency,
            icon = icon,
            color = color,
        )
    }

    /** Changes [habit] to match a valid draft. The type of a habit never changes. */
    fun applyTo(
        habit: Habit,
        at: Instant,
    ): Habit {
        require(isValid) { "HabitDraft must be valid." }
        require(type == habit.type) { "The type of a habit cannot change." }
        return habit.edit(
            name = name,
            description = description,
            targetValue = if (hasTarget) requireNotNull(parsedTarget) else habit.targetValue,
            unit = unit,
            frequency = frequency,
            icon = icon,
            color = color,
            at = at,
        )
    }

    companion object {
        const val DEFAULT_WEEKLY_TIMES: Int = 3

        fun of(habit: Habit): HabitDraft {
            val frequency = habit.frequency
            return HabitDraft(
                name = habit.name,
                description = habit.description.orEmpty(),
                type = habit.type,
                targetText = habit.targetValue.toString(),
                unit = habit.unit.orEmpty(),
                frequencyChoice =
                    when (frequency) {
                        HabitFrequency.Daily -> FrequencyChoice.DAILY
                        is HabitFrequency.Weekly -> FrequencyChoice.WEEKLY
                        HabitFrequency.None -> FrequencyChoice.NONE
                    },
                weeklyTimes = (frequency as? HabitFrequency.Weekly)?.times ?: DEFAULT_WEEKLY_TIMES,
                icon = habit.icon,
                color = habit.color,
            )
        }

        val Saver: Saver<HabitDraft, Any> =
            listSaver(
                save = { draft ->
                    listOf(
                        draft.name,
                        draft.description,
                        draft.type.name,
                        draft.targetText,
                        draft.unit,
                        draft.frequencyChoice.name,
                        draft.weeklyTimes.toString(),
                        draft.icon.name,
                        draft.color.name,
                    )
                },
                restore = { values ->
                    HabitDraft(
                        name = values[0],
                        description = values[1],
                        type = HabitType.valueOf(values[2]),
                        targetText = values[3],
                        unit = values[4],
                        frequencyChoice = FrequencyChoice.valueOf(values[5]),
                        weeklyTimes = values[6].toInt(),
                        icon = HabitIcon.valueOf(values[7]),
                        color = HabitColor.valueOf(values[8]),
                    )
                },
            )
    }
}

private fun defaultTargetFor(type: HabitType): String =
    when (type) {
        HabitType.BOOLEAN -> "1"
        HabitType.COUNT -> "5"
        HabitType.MEASURABLE -> "30"
    }
