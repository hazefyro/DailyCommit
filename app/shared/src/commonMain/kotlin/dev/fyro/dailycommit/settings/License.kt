package dev.fyro.dailycommit.settings

import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.license_apache
import dev.fyro.dailycommit.resources.license_isc_and_mit
import dev.fyro.dailycommit.resources.license_open_font
import org.jetbrains.compose.resources.StringResource

/** Work that ships inside the app and whose license asks to show its text. */
enum class License(
    /** A name, so it is the same in every language. */
    val title: String,
    internal val licenseName: StringResource,
    private val fileName: String,
) {
    DAILY_COMMIT("DailyCommit", Res.string.license_apache, "dailycommit.txt"),
    GEIST("Geist", Res.string.license_open_font, "geist.txt"),
    LUCIDE("Lucide", Res.string.license_isc_and_mit, "lucide.txt"),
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
