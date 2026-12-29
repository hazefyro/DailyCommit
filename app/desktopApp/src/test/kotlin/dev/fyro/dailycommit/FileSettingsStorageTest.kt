package dev.fyro.dailycommit

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FileSettingsStorageTest {
    private val directory: Path = Files.createTempDirectory("dailycommit-test")
    private val file = directory.resolve("settings.properties")

    @OptIn(ExperimentalPathApi::class)
    @AfterTest
    fun deleteFiles() = directory.deleteRecursively()

    @Test
    fun keepsValuesAfterReopening() {
        val storage = FileSettingsStorage(file)
        assertNull(storage.read("theme"))
        storage.write("theme", "WHITE")
        storage.write("theme", "TRUE_BLACK")
        storage.write("name", "Zażółć = #1\n")

        val reopened = FileSettingsStorage(file)
        assertEquals("TRUE_BLACK", reopened.read("theme"))
        assertEquals("Zażółć = #1\n", reopened.read("name"))
        assertEquals(listOf("settings.properties"), directory.listDirectoryEntries().map { it.name })
    }

    @Test
    fun startsEmptyWithADamagedFile() {
        file.writeText("theme=WHITE\nbroken=\\uZZZZ")
        val storage = FileSettingsStorage(file)
        assertNull(storage.read("theme"))

        storage.write("theme", "TRUE_BLACK")
        assertEquals("TRUE_BLACK", FileSettingsStorage(file).read("theme"))
    }

    @Test
    fun keepsTheChoiceWhenTheFileCannotBeWritten() {
        val storage = FileSettingsStorage(directory.resolve("missing/settings.properties"))
        storage.write("theme", "WHITE")

        assertEquals("WHITE", storage.read("theme"))
    }
}
