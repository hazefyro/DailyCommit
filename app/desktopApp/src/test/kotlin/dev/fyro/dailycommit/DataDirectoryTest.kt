package dev.fyro.dailycommit

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

class DataDirectoryTest {
    private val home = Path.of("/home/me").toAbsolutePath()

    private fun directory(
        osName: String,
        environment: Map<String, String> = emptyMap(),
        isInstalled: Boolean = true,
    ) = dataDirectory(osName, home, isInstalled, environment::get)

    @Test
    fun usesTheUsualFolderOfEachSystem() {
        val roaming = home.resolve("Roaming")

        assertEquals(home.resolve("Library/Application Support/DailyCommit"), directory("Mac OS X"))
        assertEquals(roaming.resolve("DailyCommit"), directory("Windows 11", mapOf("APPDATA" to "$roaming")))
        assertEquals(home.resolve("AppData/Roaming/DailyCommit"), directory("Windows 11"))
        assertEquals(home.resolve(".local/share/dailycommit"), directory("Linux"))
    }

    @Test
    fun linuxFollowsAnAbsoluteDataHome() {
        val dataHome = home.resolve("data")

        assertEquals(dataHome.resolve("dailycommit"), directory("Linux", mapOf("XDG_DATA_HOME" to "$dataHome")))
        for (ignored in listOf("", "data")) {
            val directory = directory("Linux", mapOf("XDG_DATA_HOME" to ignored))
            assertEquals(home.resolve(".local/share/dailycommit"), directory)
        }
    }

    @Test
    fun developmentRunsHaveTheirOwnFolder() {
        val folders =
            listOf("Mac OS X", "Windows 11", "Linux").map { directory(it, isInstalled = false).fileName.toString() }

        assertEquals(listOf("DailyCommit-dev", "DailyCommit-dev", "dailycommit-dev"), folders)
    }

    @Test
    fun environmentVariableWins() {
        val chosen = home.resolve("chosen")

        for (isInstalled in listOf(true, false)) {
            assertEquals(chosen, directory("Linux", mapOf("DAILYCOMMIT_DATA_DIR" to "$chosen"), isInstalled))
        }
    }
}
