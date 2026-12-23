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
        .split(PARAGRAPH_BREAK)
        .map { paragraph -> paragraph.trim().lines().joinToString(" ", transform = String::trim) }
        .filter(String::isNotEmpty)

/** Blank lines and lines of dashes. */
private val PARAGRAPH_BREAK = Regex("""\n[-\s]*\n""")
