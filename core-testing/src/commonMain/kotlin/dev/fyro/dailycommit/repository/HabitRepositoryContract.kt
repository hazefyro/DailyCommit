package dev.fyro.dailycommit.repository

import dev.fyro.dailycommit.backup.HabitData
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.model.activeHabits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * Behavior every [HabitRepository] must share. Extend it in the tests of each implementation.
 */
@Suppress("TooManyFunctions", "LargeClass")
abstract class HabitRepositoryContract {
    private val today = LocalDate(2026, 12, 21)
    private val yesterday = LocalDate(2026, 12, 20)
    private val t1 = Instant.parse("2026-12-21T08:00:00Z")
    private val t2 = Instant.parse("2026-12-21T09:00:00.000000001Z")
    private val t3 = Instant.parse("2026-12-21T10:00:00Z")

    private val meditate = Habit(name = "Meditate", createdAt = t1)
    private val water =
        Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(8), unit = "glasses", createdAt = t2)

    /** Every call must return a repository with its own data. */
    protected abstract fun createEmptyRepository(): HabitRepository

    private suspend fun repositoryWith(vararg habits: Habit): HabitRepository =
        createEmptyRepository().also { repository -> habits.forEach { repository.saveHabit(it) } }

    @Test
    fun startsEmpty() =
        runTest {
            val repository = createEmptyRepository()

            assertTrue(repository.observeHabits().first().isEmpty())
            assertTrue(repository.observeDailyTotals().first().isEmpty())
            assertTrue(repository.getCompletions(meditate.id, today).isEmpty())
        }

    @Test
    fun savesAndReplacesHabit() =
        runTest {
            val repository = repositoryWith(meditate)
            assertEquals(meditate, repository.getHabit(meditate.id))

            val edited = meditate.edit(name = "Meditate daily", at = t2)
            repository.saveHabit(edited)

            assertEquals(edited, repository.getHabit(meditate.id))
            assertEquals(listOf(edited), repository.observeHabits().first())
        }

    @Test
    fun keepsEveryHabitField() =
        runTest {
            val full =
                Habit(
                    name = "Run",
                    type = HabitType.MEASURABLE,
                    targetValue = Fixed.parse("5.25"),
                    unit = "km",
                    frequency = HabitFrequency.Weekly(3),
                    description = "Before work",
                    icon = HabitIcon.FOOTPRINTS,
                    color = HabitColor.TANGERINE,
                    reminderTime = LocalTime(7, 30),
                    sortOrder = 4,
                    createdAt = t1,
                    updatedAt = t2,
                    archivedAt = t2,
                )
            val withoutGoal = Habit(name = "Swim", frequency = HabitFrequency.None, createdAt = t3)

            val repository = repositoryWith(full, withoutGoal)

            assertEquals(full, repository.getHabit(full.id))
            assertEquals(withoutGoal, repository.getHabit(withoutGoal.id))
        }

    @Test
    fun archivesRestoresAndDeletesHabit() =
        runTest {
            val repository = repositoryWith(meditate)

            repository.archiveHabit(meditate.id, at = t2)
            assertEquals(meditate.archive(t2), repository.getHabit(meditate.id))

            repository.unarchiveHabit(meditate.id, at = t3)
            assertTrue(assertNotNull(repository.getHabit(meditate.id)).isActive)

            repository.deleteHabit(meditate.id, at = t3)
            assertNull(repository.getHabit(meditate.id))
            assertTrue(repository.observeHabits().first().isEmpty())
        }

    @Test
    fun lifecycleChangesIgnoreMissingHabit() =
        runTest {
            val repository = repositoryWith(meditate)
            val missingId = Uuid.generateV7()

            repository.archiveHabit(missingId, at = t2)
            repository.unarchiveHabit(missingId, at = t2)
            repository.deleteHabit(missingId, at = t2)

            assertEquals(listOf(meditate), repository.observeHabits().first())
        }

    @Test
    fun reordersActiveHabitsInOneOperation() =
        runTest {
            val read = Habit(name = "Read", sortOrder = 0, createdAt = t1)
            val run = Habit(name = "Run", sortOrder = 1, createdAt = t2)
            val code = Habit(name = "Code", sortOrder = 2, createdAt = t2)
            val repository = repositoryWith(read, run, code)

            repository.reorderHabits(listOf(read.id, code.id, run.id), at = t3)

            val active = repository.observeHabits().first().activeHabits()
            assertEquals(listOf(read.id, code.id, run.id), active.map(Habit::id))
            assertEquals(listOf(0, 1, 2), active.map(Habit::sortOrder))
            // Unchanged habit keeps its original timestamp.
            assertEquals(t1, active[0].updatedAt)
            assertEquals(t3, active[1].updatedAt)
            assertEquals(t3, active[2].updatedAt)
        }

    @Test
    fun reorderWinsOverPreviousVersionWhenClockIsBehind() =
        runTest {
            val read = Habit(name = "Read", sortOrder = 0, createdAt = t3)
            val run = Habit(name = "Run", sortOrder = 1, createdAt = t3)
            val repository = repositoryWith(read, run)
            val before = repository.exportData()

            repository.reorderHabits(listOf(run.id, read.id), at = t1)
            repository.importData(before)

            val active = repository.observeHabits().first().activeHabits()
            assertEquals(listOf(run.id, read.id), active.map(Habit::id))
            assertTrue(active.all { it.updatedAt > t3 })
        }

    @Test
    fun reorderPreservesOrderAcrossArchiveAndRestore() =
        runTest {
            val first = Habit(name = "First", sortOrder = 0, createdAt = t1)
            val second = Habit(name = "Second", sortOrder = 1, createdAt = t2)
            val third = Habit(name = "Third", sortOrder = 2, createdAt = t3)
            val repository = repositoryWith(first, second, third)

            repository.reorderHabits(listOf(third.id, first.id, second.id), at = t2)
            repository.archiveHabit(first.id, at = t2)
            assertEquals(
                listOf(third.id, second.id),
                repository
                    .observeHabits()
                    .first()
                    .activeHabits()
                    .map(Habit::id),
            )

            // Reorder while first (slot 1) is archived, then restore first.
            repository.reorderHabits(listOf(second.id, third.id), at = t3)
            repository.unarchiveHabit(first.id, at = t3)

            val active = repository.observeHabits().first().activeHabits()
            assertEquals(listOf(second.id, first.id, third.id), active.map(Habit::id))
            assertEquals(listOf(0, 1, 2), active.map(Habit::sortOrder))
        }

    @Test
    fun reorderRejectsDuplicateIdsWithoutChangingAnything() =
        runTest {
            val repository = repositoryWith(meditate.copy(sortOrder = 0), water.copy(sortOrder = 1))
            val before = repository.exportData()

            assertFailsWith<IllegalArgumentException> {
                repository.reorderHabits(listOf(meditate.id, meditate.id), at = t3)
            }
            assertEquals(before, repository.exportData())
        }

    @Test
    fun recordsCompletionWithEveryField() =
        runTest {
            val repository = repositoryWith(water)

            val recorded =
                repository
                    .recordCompletion(water.id, yesterday, value = Fixed.parse("2.5"), note = " Morning ", at = t2)

            assertEquals(water.id, recorded.habitId)
            assertEquals(yesterday, recorded.date)
            assertEquals(Fixed.parse("2.5"), recorded.value)
            assertEquals("Morning", recorded.note)
            assertEquals(t2, recorded.createdAt)
            assertEquals(listOf(recorded), repository.completions())
        }

    @Test
    fun togglesOnlyTheGivenHabitAndDay() =
        runTest {
            val other = Habit(name = "Stretch", createdAt = t2)
            val repository = repositoryWith(meditate, other)
            repository.toggleBooleanCompletion(meditate.id, yesterday, at = t1)
            repository.toggleBooleanCompletion(other.id, today, at = t1)

            assertTrue(repository.toggleBooleanCompletion(meditate.id, today, at = t2))
            assertEquals(3, repository.completions().size)

            assertFalse(repository.toggleBooleanCompletion(meditate.id, today, at = t3))
            assertEquals(
                setOf(meditate.id to yesterday, other.id to today),
                repository.completedDays(),
            )
        }

    @Test
    fun undoesCompletionsFromLatestToFirst() =
        runTest {
            val repository = repositoryWith(water)
            val first = repository.recordCompletion(water.id, today, value = Fixed.of(2), at = t1)
            val second = repository.recordCompletion(water.id, today, value = Fixed.of(3), at = t2)
            // Same timestamp as the previous entry: the one added later is the latest
            repository.recordCompletion(water.id, today, value = Fixed.of(1), at = t2)

            assertTrue(repository.undoLatestCompletion(water.id, today, at = t3))
            assertEquals(setOf(first, second), repository.completions().toSet())

            assertTrue(repository.undoLatestCompletion(water.id, today, at = t3))
            assertEquals(listOf(first), repository.completions())

            assertTrue(repository.undoLatestCompletion(water.id, today, at = t3))
            assertFalse(repository.undoLatestCompletion(water.id, today, at = t3))
            assertTrue(repository.completions().isEmpty())
        }

    @Test
    fun replacesAndClearsADay() =
        runTest {
            val repository = repositoryWith(water)
            val other = repository.recordCompletion(water.id, yesterday, at = t1)
            val first = repository.recordCompletion(water.id, today, value = Fixed.of(2), note = "Morning", at = t1)
            val second = repository.recordCompletion(water.id, today, value = Fixed.of(3), at = t2)

            repository.replaceDay(water.id, today, total = Fixed.parse("4.5"), note = "Morning\nEvening", at = t3)

            val replacement = repository.completions().single { it.date == today }
            assertEquals(Fixed.parse("4.5"), replacement.value)
            assertEquals("Morning\nEvening", replacement.note)
            assertEquals(
                setOf(other, replacement) + setOf(first, second).map { it.copy(updatedAt = t3, deletedAt = t3) },
                repository.exportData().completions.toSet(),
            )

            repository.replaceDay(water.id, today, total = Fixed.ZERO, note = "Dropped", at = t3)
            assertEquals(listOf(other), repository.completions())
        }

    @Test
    fun failedReplacementKeepsTheDay() =
        runTest {
            val repository = repositoryWith(water)
            repository.recordCompletion(water.id, today, value = Fixed.of(2), note = "Morning", at = t1)
            val before = repository.exportData()

            assertFailsWith<IllegalArgumentException> { repository.replaceDay(water.id, today, Fixed.of(-1), at = t2) }
            assertEquals(before, repository.exportData())

            repository.archiveHabit(water.id, at = t2)
            assertFailsWith<IllegalArgumentException> { repository.replaceDay(water.id, today, Fixed.ONE, at = t3) }
            assertEquals(before.completions, repository.exportData().completions)
        }

    @Test
    fun entryOperationsRejectMissingHabit() =
        runTest {
            val repository = repositoryWith(meditate)
            repository.deleteHabit(meditate.id, at = t2)

            for (id in listOf(Uuid.generateV7(), meditate.id)) {
                assertFailsWith<NoSuchElementException> { repository.recordCompletion(id, today, at = t3) }
                assertFailsWith<NoSuchElementException> { repository.toggleBooleanCompletion(id, today, at = t3) }
                assertFailsWith<NoSuchElementException> { repository.undoLatestCompletion(id, today, at = t3) }
                assertFailsWith<NoSuchElementException> { repository.replaceDay(id, today, Fixed.ONE, at = t3) }
            }
        }

    @Test
    fun rejectedEntryChangesNothing() =
        runTest {
            val repository = repositoryWith(water)
            val largest = repository.recordCompletion(water.id, today, value = Fixed(Long.MAX_VALUE), at = t1)

            assertFailsWith<IllegalArgumentException> { repository.recordCompletion(water.id, today, at = t2) }
            assertFailsWith<IllegalArgumentException> { repository.toggleBooleanCompletion(water.id, today, at = t2) }
            assertEquals(listOf(largest), repository.completions())

            repository.archiveHabit(water.id, at = t2)
            assertFailsWith<IllegalArgumentException> { repository.recordCompletion(water.id, yesterday, at = t3) }
            assertEquals(listOf(largest), repository.completions())
        }

    @Test
    fun observersSeeLaterChanges() =
        runTest {
            val repository = repositoryWith(meditate)
            val habits = async { repository.observeHabits().first { it.size == 2 } }
            val totals = async { repository.observeDailyTotals().first { it.isNotEmpty() } }

            repository.saveHabit(water)
            repository.recordCompletion(water.id, today, at = t2)

            assertEquals(setOf(meditate, water), habits.await().toSet())
            assertEquals(mapOf(water.id to mapOf(today to Fixed.ONE)), totals.await())
        }

    @Test
    fun addsUpTheEntriesOfEachHabitAndDay() =
        runTest {
            val repository = repositoryWith(meditate, water)
            repository.recordCompletion(water.id, yesterday, value = Fixed.parse("2.5"), at = t1)
            repository.recordCompletion(water.id, today, value = Fixed.parse("0.1"), at = t1)
            repository.recordCompletion(water.id, today, value = Fixed.parse("0.7"), at = t2)
            repository.recordCompletion(meditate.id, today, at = t1)
            assertEquals(
                mapOf(
                    water.id to mapOf(yesterday to Fixed.parse("2.5"), today to Fixed.parse("0.8")),
                    meditate.id to mapOf(today to Fixed.ONE),
                ),
                repository.observeDailyTotals().first(),
            )

            // A day and a habit without entries left are gone, not zero
            repository.undoLatestCompletion(water.id, today, at = t3)
            repository.replaceDay(water.id, yesterday, total = Fixed.ZERO, at = t3)
            repository.toggleBooleanCompletion(meditate.id, today, at = t3)
            assertEquals(
                mapOf(water.id to mapOf(today to Fixed.parse("0.1"))),
                repository.observeDailyTotals().first(),
            )
        }

    @Test
    fun returnsTheEntriesOfOneDayInOrder() =
        runTest {
            val repository = repositoryWith(meditate, water)
            val first = repository.recordCompletion(water.id, today, value = Fixed.of(2), note = "Morning", at = t1)
            val second = repository.recordCompletion(water.id, today, value = Fixed.of(3), at = t2)
            repository.recordCompletion(water.id, today, at = t3)
            repository.undoLatestCompletion(water.id, today, at = t3)
            repository.recordCompletion(water.id, yesterday, at = t1)
            repository.recordCompletion(meditate.id, today, at = t1)

            assertEquals(listOf(first, second), repository.getCompletions(water.id, today))
        }

    @Test
    fun ordersTheEntriesOfOneDayByCreationAfterAnImport() =
        runTest {
            val repository = repositoryWith(water)
            val later = repository.recordCompletion(water.id, today, at = t2)
            val earlier = HabitCompletion(habitId = water.id, date = today, createdAt = t1)

            repository.importData(HabitData(listOf(water), listOf(earlier)))

            assertEquals(listOf(earlier, later), repository.getCompletions(water.id, today))
        }

    @Test
    fun readsTheLatestChangeWhileObserved() =
        runTest {
            val repository = repositoryWith(meditate, water)
            backgroundScope.launch { repository.observeHabits().collect {} }
            backgroundScope.launch { repository.observeDailyTotals().collect {} }
            repository.observeDailyTotals().first()

            repeat(20) {
                val isDone = repository.toggleBooleanCompletion(meditate.id, today, at = t2)
                val expected = if (isDone) mapOf(meditate.id to mapOf(today to Fixed.ONE)) else emptyMap()
                assertEquals(expected, repository.getDailyTotals())
            }
            repository.deleteHabit(water.id, at = t2)
            assertEquals(listOf(meditate), repository.getHabits())
        }

    @Test
    fun addingOneStopsAtTheDailyTarget() =
        runTest {
            val coffee = Habit(name = "Coffee", type = HabitType.COUNT, targetValue = Fixed.ZERO, createdAt = t1)
            val repository = repositoryWith(meditate, water, coffee)
            repository.recordCompletion(water.id, today, value = Fixed.of(7), at = t1)

            assertTrue(repository.addOneTowardGoal(water.id, today, at = t2))
            val atTarget = repository.exportData()
            assertFalse(repository.addOneTowardGoal(water.id, today, at = t3))
            assertSameRecords(atTarget, repository.exportData())

            assertTrue(repository.addOneTowardGoal(water.id, yesterday, at = t3))
            repeat(3) { assertTrue(repository.addOneTowardGoal(coffee.id, today, at = t3)) }
            // Going over the target on purpose still works.
            repository.recordCompletion(water.id, today, at = t3)
            assertFailsWith<IllegalArgumentException> { repository.addOneTowardGoal(meditate.id, today, at = t3) }
        }

    @Test
    fun concurrentAddsDoNotPassTheDailyTarget() =
        runTest {
            val repository = repositoryWith(water)

            val results =
                withContext(Dispatchers.Default) {
                    List(20) { async { repository.addOneTowardGoal(water.id, today, at = t3) } }.awaitAll()
                }

            assertEquals(8, results.count { it })
            assertEquals(8, repository.completions().size)
        }

    @Test
    fun concurrentTogglesDoNotOverwriteEachOther() =
        runTest {
            val repository = repositoryWith(meditate)

            val results =
                withContext(Dispatchers.Default) {
                    List(21) { async { repository.toggleBooleanCompletion(meditate.id, today, at = t2) } }.awaitAll()
                }

            assertEquals(11, results.count { it })
            assertEquals(1, repository.completions().size)
        }

    @Test
    fun exportedDataIsIdenticalAfterImportIntoEmptyRepository() =
        runTest {
            val source = repositoryWith(meditate, water, Habit(name = "Old", createdAt = t3))
            source.recordCompletion(water.id, yesterday, value = Fixed.parse("2.5"), note = "Morning", at = t2)
            source.toggleBooleanCompletion(meditate.id, today, at = t1)
            source.toggleBooleanCompletion(meditate.id, today, at = t2)
            source.archiveHabit(water.id, at = t3)
            source.deleteHabit(
                source
                    .observeHabits()
                    .first()
                    .last()
                    .id,
                at = t3,
            )
            val exported = source.exportData()
            assertEquals(3, exported.habits.size)
            assertEquals(2, exported.completions.size)

            val target = createEmptyRepository()
            target.importData(exported)
            assertSameRecords(exported, target.exportData())

            target.importData(exported)
            assertSameRecords(exported, target.exportData())
        }

    @Test
    fun importKeepsTheLaterVersionOfEveryRecord() =
        runTest {
            val repository = repositoryWith(meditate, water.edit(name = "Water here", at = t3))
            val entry = repository.recordCompletion(water.id, today, at = t1)
            val deletedEntry = entry.copy(updatedAt = t2, deletedAt = t2)
            val added = Habit(name = "Read", createdAt = t2)

            repository.importData(
                HabitData(
                    habits = listOf(meditate.archive(t2), water.edit(name = "Water there", at = t2), added),
                    completions = listOf(deletedEntry),
                ),
            )

            assertSameRecords(
                HabitData(
                    habits = listOf(meditate.archive(t2), water.edit(name = "Water here", at = t3), added),
                    completions = listOf(deletedEntry),
                ),
                repository.exportData(),
            )
        }

    @Test
    fun importKeepsEntriesWhoseHabitIsMissing() =
        runTest {
            val repository = repositoryWith(meditate)
            val orphan = HabitCompletion(habitId = water.id, date = today, createdAt = t1)

            repository.importData(HabitData(completions = listOf(orphan)))
            assertEquals(listOf(orphan), repository.completions())

            repository.importData(HabitData(habits = listOf(water)))
            assertEquals(setOf(water.id to today), repository.completedDays())
            assertEquals(water, repository.getHabit(water.id))
        }

    @Test
    fun savingKeepsADeletedHabitDeleted() =
        runTest {
            val repository = repositoryWith(meditate)
            repository.deleteHabit(meditate.id, at = t2)
            val deleted = repository.exportData()

            repository.saveHabit(meditate.edit(name = "Meditate daily", at = t3))

            assertEquals(deleted, repository.exportData())
        }

    /** The devices use few moments and days, so clocks run backwards and updates often have the same time. */
    @Test
    fun devicesAgreeAfterRandomOfflineChanges() =
        runTest {
            repeat(20) { seed ->
                val random = Random(seed)
                val phone = repositoryWith(meditate, water)
                val computer = createEmptyRepository().apply { importData(phone.exportData()) }

                repeat(4) {
                    for (device in listOf(phone, computer)) repeat(6) { device.changeAnything(random) }
                    val phoneData = phone.exportData()
                    val computerData = computer.exportData()
                    phone.importData(computerData)
                    computer.importData(phoneData)

                    val merged = phone.exportData()
                    assertSameRecords(merged, computer.exportData())

                    for (data in listOf(phoneData, computerData, merged)) phone.importData(data)
                    assertSameRecords(merged, phone.exportData())
                }
            }
        }

    @Test
    fun changesAfterARevisionHoldOnlyWhatWasSavedLater() =
        runTest {
            val repository = repositoryWith(meditate, water)
            val entry = repository.recordCompletion(water.id, today, at = t1)
            val all = repository.getChanges(0)
            assertEquals(HabitData(listOf(meditate, water), listOf(entry)), all.data)

            repository.deleteHabit(meditate.id, at = t2)
            repository.undoLatestCompletion(water.id, today, at = t2)
            val later = repository.getChanges(all.lastRevision)

            assertEquals(
                HabitData(listOf(meditate.delete(t2)), listOf(entry.copy(updatedAt = t2, deletedAt = t2))),
                later.data,
            )
            assertTrue(later.lastRevision > all.lastRevision)
            assertEquals(HabitChanges(HabitData(), later.lastRevision), repository.getChanges(later.lastRevision))
        }

    @Test
    fun changesComeInPagesWithoutGaps() =
        runTest {
            val repository = repositoryWith(meditate)
            repeat(3) { repository.toggleBooleanCompletion(meditate.id, LocalDate(2026, 12, 1 + it), at = t1) }
            repository.saveHabit(water)
            repeat(2) { repository.recordCompletion(water.id, today, at = t1) }
            val all = repository.getChanges(0)
            assertFalse(all.hasMore)

            for (limit in 1..8) {
                val pages = mutableListOf(repository.getChanges(0, limit))
                while (pages.last().hasMore) pages += repository.getChanges(pages.last().lastRevision, limit)

                assertEquals(all.data.habits, pages.flatMap { it.data.habits }, "limit $limit")
                assertEquals(all.data.completions, pages.flatMap { it.data.completions }, "limit $limit")
                assertEquals(all.lastRevision, pages.last().lastRevision)
                assertTrue(pages.dropLast(1).all { it.data.habits.size + it.data.completions.size == limit })
            }
        }

    @Test
    fun everyEntryThatACorrectionReplacesCountsAsChanged() =
        runTest {
            val repository = repositoryWith(water)
            repository.recordCompletion(water.id, yesterday, at = t1)
            repeat(2) { repository.recordCompletion(water.id, today, at = t1) }
            val before = repository.getChanges(0).lastRevision

            repository.replaceDay(water.id, today, total = Fixed.of(5), at = t2)

            val changed = repository.getChanges(before).data.completions
            assertEquals(3, changed.size)
            assertEquals(Fixed.of(5), changed.single { it.deletedAt == null }.value)
        }

    @Test
    fun savingWithoutAChangeGivesNoNewRevision() =
        runTest {
            val old = Habit(name = "Old", sortOrder = 2, createdAt = t1)
            val repository = repositoryWith(meditate, water.copy(sortOrder = 1), old)
            repository.archiveHabit(water.id, at = t2)
            repository.deleteHabit(old.id, at = t2)
            repository.toggleBooleanCompletion(meditate.id, today, at = t2)
            val before = repository.getChanges(0)

            repository.saveHabit(meditate)
            repository.saveHabit(old.edit(name = "Older", at = t3))
            repository.archiveHabit(water.id, at = t3)
            repository.unarchiveHabit(meditate.id, at = t3)
            repository.deleteHabit(old.id, at = t3)
            repository.deleteHabit(Uuid.random(), at = t3)
            repository.reorderHabits(listOf(meditate.id), at = t3)
            repository.undoLatestCompletion(meditate.id, yesterday, at = t3)
            repository.replaceDay(meditate.id, yesterday, total = Fixed.ZERO, at = t3)
            repository.importData(before.data)
            repository
                .importData(HabitData(habits = listOf(meditate.copy(name = "Earlier", updatedAt = t1 - 1.minutes))))

            assertEquals(before, repository.getChanges(0))
        }

    @Test
    fun changesSavedDuringASyncAreNotMissed() =
        runTest {
            val repository = repositoryWith(meditate, water)
            val received = createEmptyRepository()

            withContext(Dispatchers.Default) {
                val writers =
                    List(8) { writer ->
                        launch {
                            repeat(10) { step ->
                                repository.recordCompletion(water.id, today, at = t1 + (writer * step).minutes)
                                repository.toggleBooleanCompletion(meditate.id, today, at = t2)
                                yield()
                            }
                        }
                    }
                var revision = 0L
                do {
                    val isLast = writers.none { it.isActive }
                    val changes = repository.getChanges(revision)
                    received.importData(changes.data)
                    revision = changes.lastRevision
                    // Lets the writers continue on the web, where everything shares one thread
                    yield()
                } while (!isLast)
            }

            assertSameRecords(repository.exportData(), received.exportData())
        }

    @Test
    fun keepsTheSyncProgressOfEachDevice() =
        runTest {
            val repository = repositoryWith(meditate)
            val phone = Uuid.random()
            val tablet = Uuid.random()
            assertEquals(SyncProgress(), repository.getSyncProgress(phone))
            val before = repository.getChanges(0)

            repository.saveSyncProgress(phone, SyncProgress(sentRevision = 1, receivedRevision = 7))
            repository.saveSyncProgress(tablet, SyncProgress(sentRevision = 2))
            repository
                .saveSyncProgress(phone, SyncProgress(sentRevision = 3, receivedRevision = 9, checkpoint = tablet))

            assertEquals(
                SyncProgress(sentRevision = 3, receivedRevision = 9, checkpoint = tablet),
                repository.getSyncProgress(phone),
            )
            assertEquals(SyncProgress(sentRevision = 2), repository.getSyncProgress(tablet))
            assertEquals(before, repository.getChanges(0))
        }

    @Test
    fun devicesAgreeWhenTheyExchangeOnlyChanges() =
        runTest {
            repeat(20) { seed ->
                val random = Random(seed)
                val computer = repositoryWith(meditate, water)
                val devices = List(2) { Uuid.random() to createEmptyRepository() }

                suspend fun syncAll() = devices.forEach { [id, device] -> device.exchangeChanges(id, computer) }
                syncAll()

                repeat(4) {
                    for (repository in devices.map { it.second } + computer) {
                        repeat(6) { repository.changeAnything(random) }
                    }
                    // The changes of the last device reach the first one in the second round.
                    repeat(2) { syncAll() }
                    val merged = computer.exportData()
                    for ([_, device] in devices) assertSameRecords(merged, device.exportData())

                    // What a device sent comes back to it once, changes nothing there and is not sent again.
                    syncAll()
                    for ([id, device] in devices) {
                        val progress = device.getSyncProgress(id)
                        assertEquals(HabitData(), device.getChanges(progress.sentRevision).data)
                        assertEquals(HabitData(), computer.getChanges(progress.receivedRevision).data)
                    }
                }
            }
        }

    /** Sends the changes of this device to [computer] and gets the ones from there, like a sync does. */
    private suspend fun HabitRepository.exchangeChanges(
        id: Uuid,
        computer: HabitRepository,
    ) {
        val progress = getSyncProgress(id)
        val sent = getChanges(progress.sentRevision)
        computer.importData(sent.data)
        val received = computer.getChanges(progress.receivedRevision)
        importData(received.data)
        saveSyncProgress(id, SyncProgress(sent.lastRevision, received.lastRevision))
    }

    private suspend fun HabitRepository.changeAnything(random: Random) {
        val at = t1 + random.nextInt(5).minutes
        val day = if (random.nextBoolean()) today else yesterday
        val habit = getHabit(if (random.nextBoolean()) meditate.id else water.id) ?: return
        when (random.nextInt(24)) {
            0 -> deleteHabit(habit.id, at)
            1 -> archiveHabit(habit.id, at)
            in 2..4 -> saveHabit(habit.edit(name = "Name ${random.nextInt(3)}", at = at))
            else -> if (habit.isArchived) unarchiveHabit(habit.id, at) else changeDay(habit, day, at, random)
        }
    }

    private suspend fun HabitRepository.changeDay(
        habit: Habit,
        day: LocalDate,
        at: Instant,
        random: Random,
    ) {
        when (random.nextInt(4)) {
            0 -> recordCompletion(habit.id, day, at = at)
            1 -> undoLatestCompletion(habit.id, day, at)
            2 -> replaceDay(habit.id, day, total = Fixed.of(random.nextInt(4)), at = at)
            else -> if (habit.type == HabitType.BOOLEAN) toggleBooleanCompletion(habit.id, day, at)
        }
    }

    private fun assertSameRecords(
        expected: HabitData,
        actual: HabitData,
    ) {
        assertEquals(expected.habits.sortedBy(Habit::id), actual.habits.sortedBy(Habit::id))
        assertEquals(
            expected.completions.sortedBy(HabitCompletion::id),
            actual.completions.sortedBy(HabitCompletion::id),
        )
    }

    private suspend fun HabitRepository.completedDays(): Set<Pair<Uuid, LocalDate>> =
        completions().map { completion -> completion.habitId to completion.date }.toSet()

    private suspend fun HabitRepository.completions(): List<HabitCompletion> =
        exportData().completions.filter { it.deletedAt == null }
}
