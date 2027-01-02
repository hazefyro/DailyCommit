package dev.fyro.dailycommit

import java.nio.file.Path

private const val OVERRIDE = "DAILYCOMMIT_DATA_DIR"

/** Set by the launcher of an installed app, so it is missing in a run from Gradle or an IDE. */
private const val INSTALLED_APP_PROPERTY = "jpackage.app-path"

/** The file that starts the installed app, or null in a run from Gradle or an IDE. */
internal fun installedLauncher(): Path? = System.getProperty(INSTALLED_APP_PROPERTY)?.let(Path::of)

/**
 * Where the app keeps its data: the usual folder of the system, next to it for a development run, or the one in
 * the DAILYCOMMIT_DATA_DIR environment variable.
 */
internal fun dataDirectory(
    osName: String = System.getProperty("os.name"),
    home: Path = Path.of(System.getProperty("user.home")),
    isInstalled: Boolean = installedLauncher() != null,
    environment: (String) -> String? = System::getenv,
): Path {
    fun folder(name: String): Path? = environment(name)?.takeIf(String::isNotBlank)?.let(Path::of)

    folder(OVERRIDE)?.let { return it.toAbsolutePath() }
    val suffix = if (isInstalled) "" else "-dev"
    return when {
        osName.startsWith("Mac") -> {
            home.resolve("Library/Application Support/DailyCommit$suffix")
        }

        osName.startsWith("Windows") -> {
            (folder("APPDATA") ?: home.resolve("AppData/Roaming")).resolve("DailyCommit$suffix")
        }

        else -> {
            // The specification says to ignore a relative path.
            val dataHome = folder("XDG_DATA_HOME")?.takeIf(Path::isAbsolute) ?: home.resolve(".local/share")
            dataHome.resolve("dailycommit$suffix")
        }
    }
}
