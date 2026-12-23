package dev.fyro.dailycommit.settings

import kotlin.test.Test
import kotlin.test.assertEquals

class LicenseTest {
    @Test
    fun paragraphsLoseTerminalLineBreaksAndRules() {
        val lines =
            listOf("", "  Title", "", "-----", "HEADING", "-----", "") +
                listOf("First line", "second line.\r", "\r", "", "   (a) Item", "   goes on", "") +
                listOf("PREAMBLE", "The goals", "are", "", "THE SOFTWARE", "IS PROVIDED")

        assertEquals(
            listOf("Title", "HEADING", "First line second line.", "(a) Item goes on") +
                listOf("PREAMBLE\nThe goals are", "THE SOFTWARE IS PROVIDED"),
            licenseParagraphs(lines.joinToString("\n")),
        )
    }
}
