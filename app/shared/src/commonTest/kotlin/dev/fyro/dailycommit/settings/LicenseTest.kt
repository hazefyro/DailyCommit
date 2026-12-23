package dev.fyro.dailycommit.settings

import kotlin.test.Test
import kotlin.test.assertEquals

class LicenseTest {
    @Test
    fun paragraphsLoseTerminalLineBreaksAndRules() {
        val lines =
            listOf("", "  Title", "", "-----", "HEADING", "-----", "") +
                listOf("First line", "second line.\r", "\r", "", "   (a) Item", "   goes on", "")

        assertEquals(
            listOf("Title", "HEADING", "First line second line.", "(a) Item goes on"),
            licenseParagraphs(lines.joinToString("\n")),
        )
    }
}
