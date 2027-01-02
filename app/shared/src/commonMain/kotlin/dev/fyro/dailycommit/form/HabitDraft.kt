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
import kotlinx.datetime.LocalTime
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
    val hasReminder: Boolean = false,
    /** Kept while the reminder is off, so turning it back on restores it. */
    val reminderTime: LocalTime = DEFAULT_REMINDER_TIME,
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
        get() = canDecreaseAmount(targetText)

    val frequency: HabitFrequency
        get() =
            when (frequencyChoice) {
                FrequencyChoice.DAILY -> HabitFrequency.Daily
                FrequencyChoice.WEEKLY -> HabitFrequency.Weekly(weeklyTimes)
                FrequencyChoice.NONE -> HabitFrequency.None
            }

    private val parsedTarget: Fixed?
        get() = parseAmount(targetText)

    /** Chooses the type of a new habit, with a target to start from. An existing habit keeps its target instead. */
    fun withType(type: HabitType): HabitDraft =
        if (type == this.type) this else copy(type = type, targetText = defaultTargetFor(type))

    /** Whether the new type can change which past days of the [original] habit count as done. */
    fun changesHistoryOf(original: HabitDraft): Boolean {
        val target = parsedTarget
        val originalTarget = original.parsedTarget
        return when {
            type == original.type -> false

            // Any entry is enough for a yes/no habit.
            !hasTarget -> originalTarget != null && originalTarget > Fixed.ZERO

            target == null -> false

            // Every entry of a yes/no habit is worth one.
            !original.hasTarget -> target > Fixed.ONE

            else -> target != originalTarget
        }
    }

    fun increaseTarget(): HabitDraft = copy(targetText = increaseAmount(targetText))

    fun decreaseTarget(): HabitDraft = copy(targetText = decreaseAmount(targetText))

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
            reminderTime = reminderTime.takeIf { hasReminder },
        )
    }

    /** Changes [habit] to match a valid draft. */
    fun applyTo(
        habit: Habit,
        at: Instant,
    ): Habit {
        require(isValid) { "HabitDraft must be valid." }
        return habit.edit(
            name = name,
            description = description,
            type = type,
            targetValue = if (hasTarget) requireNotNull(parsedTarget) else Fixed.ONE,
            unit = unit,
            frequency = frequency,
            icon = icon,
            color = color,
            reminderTime = reminderTime.takeIf { hasReminder },
            at = at,
        )
    }

    companion object {
        const val DEFAULT_WEEKLY_TIMES: Int = 3
        val DEFAULT_REMINDER_TIME: LocalTime = LocalTime(20, 0)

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
                hasReminder = habit.reminderTime != null,
                reminderTime = habit.reminderTime ?: DEFAULT_REMINDER_TIME,
            )
        }

        internal fun toSavedList(draft: HabitDraft): List<String> =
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
                draft.hasReminder.toString(),
                draft.reminderTime.toString(),
            )

        internal fun fromSavedList(values: List<String>): HabitDraft =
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
                hasReminder = values[9].toBoolean(),
                reminderTime = LocalTime.parse(values[10]),
            )

        val Saver: Saver<HabitDraft, Any> =
            listSaver(
                save = { toSavedList(it) },
                restore = ::fromSavedList,
            )
    }
}

private fun defaultTargetFor(type: HabitType): String =
    when (type) {
        HabitType.BOOLEAN -> "1"
        HabitType.COUNT -> "5"
        HabitType.MEASURABLE -> "30"
    }
