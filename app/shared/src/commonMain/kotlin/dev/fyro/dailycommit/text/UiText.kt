package dev.fyro.dailycommit.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Text of the interface before its language is known, so that functions outside of the composition can choose it.
 *
 * Read it with [asString] in the composition and with [load] elsewhere.
 */
@Immutable
internal sealed interface UiText

/** Text that is the same in every language, such as a number or what the user typed. */
private data class PlainText(
    val text: String,
) : UiText

private data class TextOfResource(
    val resource: StringResource,
    val arguments: List<Any>,
) : UiText

private data class TextOfQuantity(
    val resource: PluralStringResource,
    val quantity: Int,
    val arguments: List<Any>,
) : UiText

internal fun plainText(text: String): UiText = PlainText(text)

/** @param arguments fill the placeholders of [resource]. They can be texts too. */
internal fun uiText(
    resource: StringResource,
    vararg arguments: Any,
): UiText = TextOfResource(resource, arguments.toList())

/**
 * @param quantity decides between the forms of [resource].
 * @param arguments fill its placeholders. By default there is only the quantity.
 */
internal fun uiTextFor(
    quantity: Int,
    resource: PluralStringResource,
    vararg arguments: Any = arrayOf(quantity),
): UiText = TextOfQuantity(resource, quantity, arguments.toList())

@Suppress("SpreadOperator") // The resource library takes the arguments only like this.
@Composable
internal fun UiText.asString(): String =
    when (this) {
        is PlainText -> text
        is TextOfResource -> stringResource(resource, *arguments.map { it.resolved() }.toTypedArray())
        is TextOfQuantity -> pluralStringResource(resource, quantity, *arguments.map { it.resolved() }.toTypedArray())
    }

@Composable
private fun Any.resolved(): Any = if (this is UiText) asString() else this

/** Texts that were already read. */
@Immutable
internal data class KnownTexts(
    private val texts: Map<StringResource, String>,
) {
    operator fun get(resource: StringResource): String? = texts[resource]
}

/** For [using], or to pass texts to many items of a list, where reading them again in each item would take time. */
@Composable
internal fun readTexts(resources: List<StringResource>): KnownTexts =
    KnownTexts(resources.associateWith { stringResource(it) })

/** Fills in the [known] texts, so that [asString] has less to read. */
internal fun UiText.using(known: KnownTexts): UiText =
    when (this) {
        is PlainText -> {
            this
        }

        is TextOfResource -> {
            val text = if (arguments.isEmpty()) known[resource] else null
            text?.let(::PlainText) ?: copy(arguments = arguments.using(known))
        }

        is TextOfQuantity -> {
            copy(arguments = arguments.using(known))
        }
    }

private fun List<Any>.using(known: KnownTexts): List<Any> = map { if (it is UiText) it.using(known) else it }

/** In the language of the system, for text outside of the composition, such as a notification. */
@Suppress("SpreadOperator") // The resource library takes the arguments only like this.
internal suspend fun UiText.load(): String =
    when (this) {
        is PlainText -> text
        is TextOfResource -> getString(resource, *arguments.map { it.loaded() }.toTypedArray())
        is TextOfQuantity -> getPluralString(resource, quantity, *arguments.map { it.loaded() }.toTypedArray())
    }

private suspend fun Any.loaded(): Any = if (this is UiText) load() else this
