package dev.fyro.dailycommit.updates

private val VERSION = Regex("""v?(\d{1,9}(?:\.\d{1,9})*)""")

/** Compares versions as numbers. False when one of them is not a plain version such as "0.2.0" or "v0.2.0". */
internal fun isNewerVersion(
    candidate: String,
    current: String,
): Boolean {
    val new = candidate.versionParts().orEmpty()
    val old = current.versionParts().orEmpty()
    val firstDifference =
        (0 until maxOf(new.size, old.size))
            .map { new.getOrElse(it) { 0 } compareTo old.getOrElse(it) { 0 } }
            .firstOrNull { it != 0 }
    return new.isNotEmpty() && old.isNotEmpty() && firstDifference != null && firstDifference > 0
}

private fun String.versionParts(): List<Int>? =
    VERSION
        .matchEntire(this)
        ?.groupValues
        ?.get(1)
        ?.split('.')
        ?.map(String::toInt)
