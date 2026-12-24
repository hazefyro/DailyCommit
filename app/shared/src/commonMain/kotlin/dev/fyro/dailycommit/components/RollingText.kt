package dev.fyro.dailycommit.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics

private const val ROLL_MILLIS = 200

private val NUMBER = Regex("""\d+(\.\d+)?""")

/** Rolls from one value to the next like a counter: up when a number grows, down when it drops. */
@Composable
internal fun RollingText(
    value: String,
    modifier: Modifier = Modifier,
    text: @Composable (String) -> Unit,
) {
    AnimatedContent(
        targetState = value,
        modifier = modifier,
        transitionSpec = { roll(direction = compareNumbers(targetState, initialState)) },
        contentAlignment = Alignment.Center,
    ) { shown ->
        // Screen readers skip the old value.
        Box(modifier = if (shown == value) Modifier else Modifier.clearAndSetSemantics {}) { text(shown) }
    }
}

private fun roll(direction: Int) =
    ContentTransform(
        targetContentEnter = slideInVertically(tween(ROLL_MILLIS)) { it * direction } + fadeIn(tween(ROLL_MILLIS)),
        initialContentExit = slideOutVertically(tween(ROLL_MILLIS)) { -it * direction } + fadeOut(tween(ROLL_MILLIS)),
        sizeTransform = SizeTransform { _, _ -> tween(ROLL_MILLIS) },
    )

/** Compares the first number that differs, so "4 / 5" is more than "3 / 5". Zero without such a number. */
internal fun compareNumbers(
    first: String,
    second: String,
): Int =
    NUMBER
        .findAll(first)
        .zip(NUMBER.findAll(second)) { a, b -> a.value.toDouble().compareTo(b.value.toDouble()) }
        .firstOrNull { it != 0 }
        ?: 0
