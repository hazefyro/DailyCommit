package dev.fyro.dailycommit

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

/** Tells the app that the system started it, so it does not open its window when its icon can stand in for it. */
internal const val BACKGROUND_ARGUMENT = "--background"

private const val RUN_KEY = """HKEY_CURRENT_USER\Software\Microsoft\Windows\CurrentVersion\Run"""
private const val RUN_VALUE = "DailyCommit"
private const val COMMAND_TIMEOUT_SECONDS = 10L

/** Starts the app when the user logs in. Changes throw an [IOException] when the system refuses them. */
internal interface LoginItem {
    fun isOn(): Boolean

    /** Also replaces an older entry, for example after the app was moved. */
    fun turnOn()

    fun turnOff()
}

/** Returns null for an app without a [launcher], which is one that is not installed. */
internal fun loginItem(
    launcher: Path? = installedLauncher(),
    osName: String = System.getProperty("os.name"),
    home: Path = Path.of(System.getProperty("user.home")),
    environment: (String) -> String? = System::getenv,
): LoginItem? =
    when {
        launcher == null -> {
            null
        }

        osName.startsWith("Mac") -> {
            FileLoginItem(home.resolve("Library/LaunchAgents/dev.fyro.dailycommit.plist"), launchAgent(launcher))
        }

        osName.startsWith("Windows") -> {
            RegistryLoginItem(launcher)
        }

        else -> {
            val configHome =
                environment("XDG_CONFIG_HOME")?.takeIf(String::isNotBlank)?.let(Path::of)?.takeIf(Path::isAbsolute)
                    ?: home.resolve(".config")
            FileLoginItem(configHome.resolve("autostart/dailycommit.desktop"), desktopEntry(launcher))
        }
    }

/** For systems that start everything described by the files in one folder. */
private class FileLoginItem(
    private val file: Path,
    private val content: String,
) : LoginItem {
    override fun isOn(): Boolean = Files.exists(file)

    override fun turnOn() {
        Files.createDirectories(file.parent)
        Files.writeString(file, content)
    }

    override fun turnOff() {
        Files.deleteIfExists(file)
    }
}

private fun launchAgent(launcher: Path): String {
    val path =
        launcher
            .toString()
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
    return """
        <?xml version="1.0" encoding="UTF-8"?>
        <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
        <plist version="1.0">
        <dict>
            <key>Label</key>
            <string>dev.fyro.dailycommit</string>
            <key>ProgramArguments</key>
            <array>
                <string>$path</string>
                <string>$BACKGROUND_ARGUMENT</string>
            </array>
            <key>RunAtLoad</key>
            <true/>
            <key>ProcessType</key>
            <string>Interactive</string>
        </dict>
        </plist>
        """.trimIndent() + "\n"
}

private fun desktopEntry(launcher: Path): String {
    // The format unescapes backslashes twice: in every value, and then inside the quotes of a command.
    val path =
        launcher
            .toString()
            .replace(Regex("""["`$\\]""")) { """\${it.value}""" }
            .replace("""\""", """\\""")
            .replace("%", "%%")
    return """
        [Desktop Entry]
        Type=Application
        Name=DailyCommit
        Exec="$path" $BACKGROUND_ARGUMENT
        """.trimIndent() + "\n"
}

/** Uses the registry of the user, which needs no administrator. */
internal class RegistryLoginItem(
    private val launcher: Path,
    /** Runs a command and returns its exit code. */
    private val run: (List<String>) -> Int = ::runCommand,
) : LoginItem {
    override fun isOn(): Boolean =
        try {
            hasEntry()
        } catch (_: IOException) {
            false
        }

    /** Imports a file, because quotes inside an argument of a Windows command are not reliable. */
    override fun turnOn() {
        val file = Files.createTempFile("dailycommit", ".reg")
        try {
            // The byte order mark tells that the file is UTF-16.
            Files.writeString(file, "\uFEFF" + registryFile(), Charsets.UTF_16LE)
            runOrThrow(listOf("reg", "import", file.toString()))
        } finally {
            Files.deleteIfExists(file)
        }
    }

    override fun turnOff() {
        if (hasEntry()) runOrThrow(listOf("reg", "delete", RUN_KEY, "/v", RUN_VALUE, "/f"))
    }

    private fun hasEntry(): Boolean = run(listOf("reg", "query", RUN_KEY, "/v", RUN_VALUE)) == 0

    private fun registryFile(): String {
        val command = """"$launcher" $BACKGROUND_ARGUMENT""".replace("""\""", """\\""").replace("\"", """\"""")
        return listOf("Windows Registry Editor Version 5.00", "", "[$RUN_KEY]", """"$RUN_VALUE"="$command"""", "")
            .joinToString("\r\n")
    }

    private fun runOrThrow(command: List<String>) {
        val exitCode = run(command)
        if (exitCode != 0) throw IOException("${command.take(2)} failed with $exitCode")
    }
}

private fun runCommand(command: List<String>): Int {
    val process =
        ProcessBuilder(command)
            .redirectErrorStream(true)
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .start()
    if (!process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
        process.destroy()
        throw IOException("${command.take(2)} did not end")
    }
    return process.exitValue()
}
