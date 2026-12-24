package dev.fyro.dailycommit.widget

import android.app.AlarmManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import dev.fyro.dailycommit.domain.DailyTotals
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.repository.saveQuickEntry
import dev.fyro.dailycommit.settings.SettingsStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.uuid.Uuid

/** The shortest window that Android 12 and newer accept. */
private val NEW_DAY_WINDOW = 10.minutes

/** What a widget showed last, to skip updates that change nothing. */
private data class ShownWidget(
    val widget: HabitWidget,
    val look: HabitWidgetLook,
)

private data class Today(
    val date: LocalDate,
    val timeZone: TimeZone,
)

/**
 * Keeps the widgets on the home screen up to date.
 *
 * Everything is worked out again from the habits on every change, so it does not matter how often that happens.
 */
class HabitWidgets(
    private val context: Context,
    private val repository: HabitRepository,
    private val settingsStore: SettingsStore,
) {
    /** Null on a device without a home screen that shows widgets. */
    private val manager: AppWidgetManager? = AppWidgetManager.getInstance(context)
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val choices = HabitWidgetChoices(context)
    private val views by lazy { HabitWidgetViews(context) }
    private val mutex = Mutex()
    private val shown = mutableMapOf<Int, ShownWidget>()
    private val hasWidgets = MutableStateFlow(findWidgetIds().isNotEmpty())

    /** Updates the widgets after every change, for as long as the app runs. Reads nothing while there are none. */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun followChanges() {
        val theme = settingsStore.settings.map { it.theme }.distinctUntilChanged()
        hasWidgets
            .flatMapLatest { hasWidgets ->
                if (hasWidgets) {
                    combine(repository.observeHabits(), repository.observeDailyTotals(), theme) { _, _, _ -> }
                } else {
                    emptyFlow()
                }
            }.conflate()
            .collect { update() }
    }

    /** @param redraw also updates widgets that did not change, for when the system may have lost them. */
    suspend fun update(redraw: Boolean = false) =
        mutex.withLock {
            val widgetIds = findWidgetIds()
            hasWidgets.value = widgetIds.isNotEmpty()
            shown.keys.retainAll(widgetIds.toSet())
            val timeZone = TimeZoneContext.System.currentTimeZone()
            val today =
                Today(
                    Clock.System
                        .now()
                        .toLocalDateTime(timeZone)
                        .date,
                    timeZone,
                )
            setNewDayAlarm(today, isNeeded = widgetIds.isNotEmpty())
            if (widgetIds.isEmpty()) return@withLock

            // Read here and not from the flows, whose totals can be from just before the latest change.
            val habits = repository.getHabits().associateBy { it.id }
            val totalsByHabit = repository.getDailyTotals()
            for (widgetId in widgetIds) {
                val widget = loadWidget(choices[widgetId], habits, totalsByHabit, today)
                val look = views.lookOf(manager?.getAppWidgetOptions(widgetId), settingsStore.settings.value.theme)
                val new = ShownWidget(widget, look)
                if (redraw || shown[widgetId] != new) {
                    manager?.updateAppWidget(widgetId, views.create(widgetId, widget, look))
                    shown[widgetId] = new
                }
            }
        }

    fun habitOf(widgetId: Int): Uuid? = choices[widgetId]

    suspend fun choose(
        widgetId: Int,
        habitId: Uuid,
    ) {
        choices[widgetId] = habitId
        update()
    }

    fun forget(widgetIds: IntArray) = choices.remove(widgetIds)

    fun move(
        oldWidgetIds: IntArray,
        newWidgetIds: IntArray,
    ) = choices.move(oldWidgetIds, newWidgetIds)

    /** Saves what a tap on the button means now, even if the widget is from an earlier day. */
    suspend fun saveEntry(habitId: Uuid) {
        val habit = repository.getHabit(habitId)?.takeIf { it.isActive } ?: return
        val timeZone = TimeZoneContext.System.currentTimeZone()
        val now = Clock.System.now()
        try {
            repository.saveQuickEntry(habit, date = now.toLocalDateTime(timeZone).date, at = now)
        } catch (_: IllegalArgumentException) {
            // The habit was archived meanwhile, or the amount is too large. The update after this shows what is saved.
        }
    }

    suspend fun restore(habitId: Uuid) = repository.unarchiveHabit(habitId)

    private suspend fun loadWidget(
        habitId: Uuid?,
        habits: Map<Uuid, Habit>,
        totalsByHabit: Map<Uuid, DailyTotals>,
        today: Today,
    ): HabitWidget {
        val habit = habits[habitId] ?: return loadWidgetWithoutHabit(wasDeleted = habitId != null)
        return loadHabitWidget(habit, totalsByHabit[habit.id].orEmpty(), today.date, today.timeZone)
    }

    /** Does not wake the phone. Nobody sees the widget before that, and then the alarm comes right away. */
    private fun setNewDayAlarm(
        today: Today,
        isNeeded: Boolean,
    ) {
        val intent = context.newDayIntent()
        if (isNeeded) {
            val midnight =
                today.date
                    .plus(1, DateTimeUnit.DAY)
                    .atStartOfDayIn(today.timeZone)
                    .toEpochMilliseconds()
            alarmManager.setWindow(AlarmManager.RTC, midnight, NEW_DAY_WINDOW.inWholeMilliseconds, intent)
        } else {
            alarmManager.cancel(intent)
        }
    }

    private fun findWidgetIds(): IntArray =
        manager?.getAppWidgetIds(ComponentName(context, HabitWidgetProvider::class.java)) ?: IntArray(0)
}
