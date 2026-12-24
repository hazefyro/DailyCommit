package dev.fyro.dailycommit.model

private val STOP_WORDS =
    setOf("a", "an", "and", "at", "by", "for", "in", "my", "no", "of", "on", "out", "the", "to", "up", "with")
private const val EXACT_PHRASE_SCORE = 120
private const val MULTI_WORD_PHRASE_SCORE = 100
private const val EXACT_WORD_SCORE = 60
private const val EXTENSION_MATCH_SCORE = 40
private const val PREFIX_MATCH_SCORE = 20
private const val POPULAR_TIEBREAKER = 5
private const val NAME_TIEBREAKER = 3
private const val MIN_PREFIX_LENGTH = 3
private const val MIN_EXTENSION_TERM_LENGTH = 4

/**
 * Finds icons by their names in the language of the interface, and by the English keywords of [HabitIcon].
 *
 * @param names has a name for every icon.
 * @param categoryNames has a name for every category.
 */
class HabitIconSearch(
    names: Map<HabitIcon, String>,
    categoryNames: Map<HabitIconCategory, String>,
) {
    private val terms =
        HabitIcon.entries.map { IconTerms(it, names.getValue(it), categoryNames.getValue(it.category)) }

    fun search(query: String): List<HabitIcon> {
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return HabitIcon.entries
        val queryTokens = tokenize(normalized)
        return terms
            .mapNotNull { icon ->
                val score = icon.searchScore(normalized, queryTokens)
                if (score > 0) icon.icon to score else null
            }.sortedByDescending { it.second }
            .map { it.first }
    }

    /** Suggests a fitting icon for a habit name as the user types, or null when no icon matches confidently. */
    fun suggestForName(name: String): HabitIcon? {
        val normalized = normalizePhrase(name)
        val tokens = if (normalized.length >= MIN_PREFIX_LENGTH) tokenize(normalized) else emptyList()
        if (tokens.isEmpty()) return null

        var bestIcon: HabitIcon? = null
        var bestScore = 0
        for (icon in terms) {
            val score = icon.suggestionScore(normalized, tokens)
            if (score > bestScore) {
                bestScore = score
                bestIcon = icon.icon
            }
        }
        return bestIcon
    }
}

/** The lowercase words that find one icon. */
private class IconTerms(
    val icon: HabitIcon,
    name: String,
    categoryName: String,
) {
    private val name = name.lowercase()
    private val category = categoryName.lowercase()
    private val lucideName = icon.lucideName.lowercase()
    private val keywords = icon.keywords.map { it.lowercase() }
    private val all = listOf(this.name, lucideName, lucideName.replace('-', ' ')) + keywords
    private val nameWords = tokenize(this.name)
    private val suggestionWords =
        (nameWords + tokenize(lucideName) + keywords.filter { ' ' !in it }.flatMap(::tokenize)).toSet() - STOP_WORDS

    fun searchScore(
        normalized: String,
        queryTokens: List<String>,
    ): Int {
        val primary = listOf(name, lucideName)
        return when {
            primary.any { it == normalized } -> 100
            keywords.any { it == normalized } -> 90
            primary.any { it.startsWith(normalized) } -> 80
            keywords.any { it.startsWith(normalized) } -> 70
            primary.any { it.contains(normalized) } -> 60
            keywords.any { it.contains(normalized) } -> 50
            category.contains(normalized) -> 40
            matchesAllTokens(queryTokens) -> 30
            else -> 0
        }
    }

    private fun matchesAllTokens(queryTokens: List<String>): Boolean =
        queryTokens.size > 1 &&
            queryTokens.all { token -> all.any { it.contains(token) } || category.contains(token) }

    fun suggestionScore(
        normalizedPhrase: String,
        tokens: List<String>,
    ): Int {
        var score = 0
        if (normalizedPhrase in all) {
            score += EXACT_PHRASE_SCORE
        } else {
            val padded = " $normalizedPhrase "
            if (all.any { ' ' in it && padded.contains(" $it ") }) {
                score += MULTI_WORD_PHRASE_SCORE
            }
        }

        for (token in tokens) {
            score += tokenScore(token)
        }

        if (score == 0) return 0
        if (icon.isPopular) score += POPULAR_TIEBREAKER
        if (tokens.any { it in nameWords }) score += NAME_TIEBREAKER
        return score
    }

    private fun tokenScore(token: String): Int =
        when {
            token in STOP_WORDS -> {
                0
            }

            token in suggestionWords -> {
                EXACT_WORD_SCORE
            }

            token.length >= MIN_EXTENSION_TERM_LENGTH &&
                suggestionWords.any { it.length >= MIN_EXTENSION_TERM_LENGTH && token.startsWith(it) } -> {
                EXTENSION_MATCH_SCORE
            }

            token.length >= MIN_PREFIX_LENGTH && suggestionWords.any { it.startsWith(token) } -> {
                PREFIX_MATCH_SCORE
            }

            else -> {
                0
            }
        }
}

private fun normalizePhrase(text: String): String = tokenize(text.lowercase()).joinToString(" ")

/** The words of [text]: runs of letters and digits, in any alphabet. */
private fun tokenize(text: String): List<String> =
    buildList {
        var start = -1
        for (index in 0..text.length) {
            if (index < text.length && text[index].isLetterOrDigit()) {
                if (start < 0) start = index
            } else if (start >= 0) {
                add(text.substring(start, index))
                start = -1
            }
        }
    }
