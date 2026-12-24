package dev.fyro.dailycommit.updates

/** Always leads to the newest release, so the address does not have to come from the network. */
internal const val LATEST_RELEASE_PAGE = "https://github.com/hazefyro/DailyCommit/releases/latest"

/** What came back when the app asked for the latest release. */
sealed interface ReleaseAnswer {
    data class Latest(
        /** For example "v0.2.0". */
        val version: String,
    ) : ReleaseAnswer

    /** The server answered with an error, a rate limit or something unreadable. */
    data object Refused : ReleaseAnswer

    /** The request did not get through, for example without a network. */
    data object Unreachable : ReleaseAnswer
}

/** Asks for the latest release. Reports every failure as an answer and never throws one. */
fun interface ReleaseSource {
    suspend fun latestRelease(): ReleaseAnswer
}
