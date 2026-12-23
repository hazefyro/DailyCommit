package dev.fyro.dailycommit.settings

import dev.fyro.dailycommit.resources.Res

/** Work that ships inside the app and whose license asks to show its text. */
enum class License(
    val title: String,
    val licenseName: String,
    private val fileName: String,
) {
    DAILY_COMMIT("DailyCommit", "Apache License 2.0", "dailycommit.txt"),
    GEIST("Geist", "SIL Open Font License 1.1", "geist.txt"),
    LUCIDE("Lucide", "ISC and MIT licenses", "lucide.txt"),
    ;

    suspend fun readParagraphs(): List<String> =
        licenseParagraphs(Res.readBytes("files/licenses/$fileName").decodeToString())
}

/** Joins lines that were wrapped for a wide terminal, so the text can wrap to the screen instead. */
internal fun licenseParagraphs(text: String): List<String> =
    text
        .lines()
        .map(String::trim)
        .joinToString("\n") { line -> if (line.all { it == '-' }) "" else line }
        .split(BLANK_LINES)
        .map { joinWrappedLines(it.trim().lines()) }
        .filter(String::isNotEmpty)

/** Keeps a heading in capitals on its own line. */
private fun joinWrappedLines(lines: List<String>): String {
    val startsWithHeading = lines.size > 1 && lines[0] == lines[0].uppercase() && lines[1] != lines[1].uppercase()
    return if (startsWithHeading) {
        lines[0] + "\n" + lines.drop(1).joinToString(" ")
    } else {
        lines.joinToString(" ")
    }
}

private val BLANK_LINES = Regex("\n{2,}")
