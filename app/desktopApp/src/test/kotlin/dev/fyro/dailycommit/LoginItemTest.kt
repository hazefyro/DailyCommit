package dev.fyro.dailycommit

import org.w3c.dom.Element
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.io.path.readText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LoginItemTest {
    private val home: Path = Files.createTempDirectory("dailycommit-test")

    @OptIn(ExperimentalPathApi::class)
    @AfterTest
    fun deleteFiles() = home.deleteRecursively()

    @Test
    fun onlyAnInstalledAppHasOne() {
        for (system in listOf("Mac OS X", "Windows 11", "Linux")) assertNull(item(system, launcher = null))
        assertIs<RegistryLoginItem>(item("Windows 11", "C:/DailyCommit/DailyCommit.exe"))
    }

    @Test
    fun macOsStartsTheAppFromALaunchAgent() {
        // Windows, where this test also runs, does not allow < in a path.
        val folder = if (File.separatorChar == '/') "Me & You <3" else "Me & You"
        val launcher = systemPath("/Applications/$folder/DailyCommit.app/Contents/MacOS/DailyCommit")
        val item = assertNotNull(item("Mac OS X", launcher))
        val file = home.resolve("Library/LaunchAgents/dev.fyro.dailycommit.plist")

        item.checkTurningOnAndOff {
            val factory = DocumentBuilderFactory.newInstance()
            // Without this the parser downloads the description of the format.
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
            val document = Files.newInputStream(file).use(factory.newDocumentBuilder()::parse)
            val arguments = document.getElementsByTagName("array").item(0) as Element
            val strings = arguments.getElementsByTagName("string")
            assertEquals(launcher, strings.item(0).textContent)
            assertEquals(BACKGROUND_ARGUMENT, strings.item(1).textContent)
        }
    }

    @Test
    fun linuxStartsTheAppFromTheAutostartFolder() {
        val item = assertNotNull(item("Linux", "/opt/daily commit/100%/DailyCommit"))
        val file = home.resolve(".config/autostart/dailycommit.desktop")

        item.checkTurningOnAndOff {
            val launcher = systemPath("/opt/daily commit/100%%/DailyCommit")
            assertTrue("Exec=\"$launcher\" --background" in file.readText().lines())
        }
    }

    @Test
    fun linuxUsesTheConfigurationFolderOfTheUser() {
        val folder = home.resolve("config")
        val item = item("Linux", "/opt/DailyCommit", mapOf("XDG_CONFIG_HOME" to folder.toString()))

        assertNotNull(item).turnOn()

        assertTrue(Files.exists(folder.resolve("autostart/dailycommit.desktop")))
    }

    @Test
    fun windowsStartsTheAppFromTheRegistry() {
        val commands = mutableListOf<List<String>>()
        var imported = ""
        val item =
            RegistryLoginItem(Path.of("""C:\Program Files\DailyCommit\DailyCommit.exe""")) { command ->
                commands += command
                if (command[1] == "import") imported = Files.readString(Path.of(command[2]), Charsets.UTF_16)
                0
            }

        item.turnOn()

        assertEquals(
            listOf(
                "Windows Registry Editor Version 5.00",
                "",
                """[HKEY_CURRENT_USER\Software\Microsoft\Windows\CurrentVersion\Run]""",
                """"DailyCommit"="\"C:\\Program Files\\DailyCommit\\DailyCommit.exe\" --background"""",
                "",
            ),
            imported.split("\r\n"),
        )
        assertFalse(Files.exists(Path.of(commands.single()[2])))

        item.turnOff()
        assertEquals(listOf("import", "query", "delete"), commands.map { it[1] })
    }

    @Test
    fun aRefusedChangeOfTheRegistryFails() {
        val item = RegistryLoginItem(Path.of("DailyCommit.exe")) { 1 }

        assertFalse(item.isOn())
        assertFailsWith<IOException> { item.turnOn() }
        item.turnOff()
    }

    private fun LoginItem.checkTurningOnAndOff(checkFile: () -> Unit) {
        assertFalse(isOn())
        turnOff()
        repeat(2) { turnOn() }
        assertTrue(isOn())
        checkFile()
        turnOff()
        assertFalse(isOn())
    }

    /** The way the system that runs the test writes the [path]. */
    private fun systemPath(path: String) = path.replace('/', File.separatorChar)

    private fun item(
        osName: String,
        launcher: String?,
        environment: Map<String, String> = emptyMap(),
    ) = loginItem(launcher?.let(Path::of), osName, home, environment::get)
}
