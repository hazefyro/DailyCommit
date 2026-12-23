package dev.fyro.dailycommit.settings

import dev.fyro.dailycommit.backup.HabitData
import dev.fyro.dailycommit.backup.ImportSummary
import dev.fyro.dailycommit.backup.toBackupText
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.repository.InMemoryHabitRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

class BackupViewModelTest {
    private val t1 = Instant.parse("2026-12-20T08:00:00Z")
    private val t2 = Instant.parse("2026-12-21T08:00:00Z")
    private val read = Habit(name = "Read", createdAt = t1)
    private val old = Habit(name = "Old", createdAt = t1).delete(t2)
    private val entry = HabitCompletion(habitId = read.id, date = LocalDate(2026, 12, 20), createdAt = t1)
    private val data = HabitData(listOf(read, old), listOf(entry))

    @Test
    fun exportedFileCanBeImportedIntoAnEmptyApp() =
        runTest {
            val file = FakeFile()
            val source = viewModel(InMemoryHabitRepository(data.habits, data.completions))
            source.export(file)
            assertEquals(BackupMessage.EXPORTED, source.nextMessage())

            val repository = InMemoryHabitRepository()
            val target = viewModel(repository)
            target.prepareImport(file)
            assertEquals(ImportSummary(addedHabits = 1, addedEntries = 1), target.nextPreview().summary)
            assertEquals(HabitData(), repository.exportData())

            target.confirmImport()
            assertEquals(BackupMessage.IMPORTED, target.nextMessage())
            assertNull(target.uiState.value.preview)
            assertEquals(data, repository.exportData())

            target.prepareImport(file)
            assertNull(target.uiState.value.message)
            assertEquals(BackupMessage.UP_TO_DATE, target.nextMessage())
            assertEquals(data, repository.exportData())
        }

    @Test
    fun cancelledImportChangesNothing() =
        runTest {
            val repository = InMemoryHabitRepository()
            val viewModel = viewModel(repository)
            viewModel.prepareImport(FakeFile(data.toBackupText(t2)))
            viewModel.nextPreview()

            viewModel.cancelImport()
            viewModel.confirmImport()

            assertEquals(BackupUiState(), viewModel.uiState.value)
            assertEquals(HabitData(), repository.exportData())
        }

    @Test
    fun explainsWhyAFileCannotBeUsed() =
        runTest {
            val text = data.toBackupText(t2)
            val repository = InMemoryHabitRepository()
            val expected =
                mapOf(
                    null to BackupMessage.READ_FAILED,
                    text.dropLast(5) to BackupMessage.DAMAGED,
                    text.replace("\"formatVersion\":1", "\"formatVersion\":99") to BackupMessage.NEWER_FORMAT,
                )

            for ((content, message) in expected) {
                val viewModel = viewModel(repository)
                viewModel.prepareImport(FakeFile(content))
                assertEquals(message, viewModel.nextMessage())
                assertNull(viewModel.uiState.value.preview)
            }
            assertEquals(HabitData(), repository.exportData())
        }

    @Test
    fun rejectsAFileThatDoesNotFitTheExistingEntries() =
        runTest {
            val repository = InMemoryHabitRepository(data.habits, data.completions)
            val largest = entry.copy(id = Uuid.generateV7(), value = Fixed(Long.MAX_VALUE))
            val viewModel = viewModel(repository)

            viewModel.prepareImport(FakeFile(HabitData(completions = listOf(largest)).toBackupText(t2)))

            assertEquals(BackupMessage.DAMAGED, viewModel.nextMessage())
            assertEquals(data, repository.exportData())
        }

    @Test
    fun reportsFailedSaves() =
        runTest {
            val exporting = viewModel(InMemoryHabitRepository())
            exporting.export(FakeFile(isWritable = false))
            assertEquals(BackupMessage.EXPORT_FAILED, exporting.nextMessage())

            val rejecting =
                object : HabitRepository by InMemoryHabitRepository() {
                    override suspend fun importData(data: HabitData): Unit = throw IllegalArgumentException("Date")
                }
            val importing = viewModel(rejecting)
            importing.prepareImport(FakeFile(data.toBackupText(t2)))
            importing.nextPreview()
            importing.confirmImport()
            assertEquals(BackupMessage.DAMAGED, importing.nextMessage())
        }

    @Test
    fun describesOnlyWhatChanges() {
        val expected =
            mapOf(
                ImportSummary(addedHabits = 2, addedEntries = 1) to "Adds 2 habits and 1 entry.",
                ImportSummary(changedEntries = 3) to "Updates 3 entries.",
                ImportSummary(1, 1, 5, 2) to "Adds 1 habit and 5 entries. Updates 1 habit and 2 entries.",
            )
        for ((summary, text) in expected) assertEquals(text, summary.describe())
    }

    private fun TestScope.viewModel(repository: HabitRepository) =
        BackupViewModel(repository = repository, scope = backgroundScope)

    private suspend fun BackupViewModel.nextMessage() = uiState.first { it.message != null }.message

    private suspend fun BackupViewModel.nextPreview() = assertNotNull(uiState.first { it.preview != null }.preview)

    private class FakeFile(
        private var text: String? = null,
        private val isWritable: Boolean = true,
    ) : BackupFile {
        override suspend fun read(): String? = text

        override suspend fun write(text: String): Boolean {
            if (isWritable) this.text = text
            return isWritable
        }
    }
}
