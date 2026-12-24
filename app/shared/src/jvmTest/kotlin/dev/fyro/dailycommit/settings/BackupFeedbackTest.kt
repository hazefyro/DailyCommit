package dev.fyro.dailycommit.settings

import dev.fyro.dailycommit.backup.ImportSummary
import dev.fyro.dailycommit.text.assertText
import kotlin.test.Test

class BackupFeedbackTest {
    @Test
    fun describesOnlyWhatChanges() {
        val expected =
            mapOf(
                ImportSummary(addedHabits = 2, addedEntries = 1) to
                    "Adds 2 habits and 1 entry. Everything else stays as it is.",
                ImportSummary(changedEntries = 3) to "Updates 3 entries. Everything else stays as it is.",
                ImportSummary(1, 1, 5, 2) to
                    "Adds 1 habit and 5 entries. Updates 1 habit and 2 entries. Everything else stays as it is.",
            )
        for ((summary, text) in expected) assertText(text, describeImport(summary))
    }
}
