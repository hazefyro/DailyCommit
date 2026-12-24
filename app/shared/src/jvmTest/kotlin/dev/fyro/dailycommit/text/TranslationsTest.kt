package dev.fyro.dailycommit.text

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals

private val RESOURCES = File("src/commonMain/composeResources")
private val ANDROID_LANGUAGES = File("../androidApp/src/main/res/xml/locales_config.xml")

class TranslationsTest {
    @Test
    fun everyTranslationHasTheTextsAndPlaceholdersOfTheEnglishOne() {
        val english = readTexts(RESOURCES.resolve("values/strings.xml").readText())
        assertEquals(emptyList(), findProblems(english, english), "values")
        for (translation in translations()) {
            val texts = readTexts(translation.resolve("strings.xml").readText())
            assertEquals(emptyList(), findProblems(english, texts), translation.name)
        }
    }

    @Test
    fun androidOffersEveryLanguage() {
        val locales = parse(ANDROID_LANGUAGES.readText()).children().map { it.getAttribute("android:name") }

        assertEquals(setOf("en") + translations().map { languageTag(it.name) }, locales.toSet())
    }

    @Test
    fun problemsOfATranslationAreFound() {
        val english =
            readTexts(
                """
                <resources>
                    <string name="title">Settings</string>
                    <string name="date">%1${'$'}s %2${'$'}d</string>
                    <string name="old">Old</string>
                    <plurals name="days"><item quantity="one">Once</item><item quantity="other">%1${'$'}d days</item></plurals>
                    <plurals name="weeks"><item quantity="other">%1${'$'}d weeks</item></plurals>
                </resources>
                """,
            )
        val translation =
            readTexts(
                """
                <resources>
                    <string name="title"> </string>
                    <string name="date">%2${'$'}d %1${'$'}d</string>
                    <string name="new">New</string>
                    <plurals name="days"><item quantity="one">Raz</item><item quantity="few">dni</item></plurals>
                    <plurals name="weeks"><item quantity="other">%d tygodni</item></plurals>
                </resources>
                """,
            )

        assertEquals(
            listOf(
                "title is empty",
                "date has %1\$d, %2\$d instead of %1\$s, %2\$d",
                "old is missing",
                "days/other is missing",
                "days/few has no placeholders instead of %1\$d",
                "weeks/other has a placeholder without a number",
                "new is not in English",
            ),
            findProblems(english, translation),
        )
        assertEquals("pt-BR", languageTag("values-pt-rBR"))
    }

    private fun translations() =
        RESOURCES.listFiles { it.isDirectory && it.name.startsWith("values-") }.orEmpty().sortedBy { it.name }

    private fun languageTag(folder: String) = folder.removePrefix("values-").replace("-r", "-")
}

/** The forms of a text by quantity. A text without plurals has one form, named "". */
private typealias Texts = Map<String, Map<String, String>>

private val PLACEHOLDER = Regex("""%\d+\$[ds]""")
private val UNNUMBERED_PLACEHOLDER = Regex("""%[ds]""")

/** These forms can say the number in words, such as "once a week". */
private val FORMS_WITHOUT_NUMBER = setOf("zero", "one", "two")

private fun readTexts(xml: String): Texts =
    parse(xml.trim()).children().associate { text ->
        val forms =
            if (text.tagName == "plurals") {
                text.children().associate { it.getAttribute("quantity") to it.textContent }
            } else {
                mapOf("" to text.textContent)
            }
        text.getAttribute("name") to forms
    }

private fun findProblems(
    english: Texts,
    translation: Texts,
): List<String> =
    english.flatMap { (name, englishForms) ->
        val forms = translation[name]
        val englishForm = englishForms[""] ?: englishForms.getValue("other")
        val required = if ("" in englishForms) "" else "other"
        if (forms == null) {
            listOf("$name is missing")
        } else {
            listOfNotNull("$name/$required is missing".takeIf { required !in forms }) +
                forms.mapNotNull { (quantity, text) ->
                    findProblem(englishForm, text, quantity)?.let { "$name/$quantity $it".replace("/ ", " ") }
                }
        }
    } + (translation.keys - english.keys).map { "$it is not in English" }

private fun findProblem(
    english: String,
    text: String,
    quantity: String,
): String? {
    val expected = placeholders(english)
    val actual = placeholders(text)
    val isComplete = if (quantity in FORMS_WITHOUT_NUMBER) expected.containsAll(actual) else expected == actual
    return when {
        text.isBlank() -> "is empty"
        UNNUMBERED_PLACEHOLDER in text -> "has a placeholder without a number"
        isComplete -> null
        else -> "has ${actual.describe()} instead of ${expected.describe()}"
    }
}

private fun placeholders(text: String) = PLACEHOLDER.findAll(text).map { it.value }.toSortedSet()

private fun Set<String>.describe() = if (isEmpty()) "no placeholders" else joinToString()

private fun parse(xml: String): Element =
    DocumentBuilderFactory
        .newInstance()
        .newDocumentBuilder()
        .parse(xml.byteInputStream())
        .documentElement

private fun Element.children(): List<Element> =
    List(childNodes.length) { childNodes.item(it) }.filterIsInstance<Element>()
