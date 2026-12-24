package dev.fyro.dailycommit.text

import kotlinx.coroutines.runBlocking
import kotlin.test.assertEquals

/**
 * The English text. Tests that read resources run only on the JVM, because Android host tests and web tests
 * cannot load them.
 */
internal fun UiText.read(): String = runBlocking { load() }

internal fun assertText(
    expected: String,
    actual: UiText?,
) = assertEquals(expected, actual?.read())
