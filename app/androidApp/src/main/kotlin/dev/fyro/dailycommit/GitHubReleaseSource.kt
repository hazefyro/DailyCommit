package dev.fyro.dailycommit

import dev.fyro.dailycommit.updates.ReleaseAnswer
import dev.fyro.dailycommit.updates.ReleaseSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

private const val LATEST_RELEASE_API = "https://api.github.com/repos/hazefyro/DailyCommit/releases/latest"
private const val TIMEOUT_MILLIS = 10_000

/** Asks GitHub, which leaves out drafts and pre-releases on its own. */
class GitHubReleaseSource : ReleaseSource {
    override suspend fun latestRelease(): ReleaseAnswer =
        withContext(Dispatchers.IO) {
            try {
                request()
            } catch (_: IOException) {
                ReleaseAnswer.Unreachable
            } catch (_: SecurityException) {
                // Some systems let the user take the network away from an app.
                ReleaseAnswer.Unreachable
            } catch (_: JSONException) {
                ReleaseAnswer.Refused
            }
        }

    private fun request(): ReleaseAnswer {
        val connection = URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            // GitHub requires one, and the default names the phone model and its Android version.
            connection.setRequestProperty("User-Agent", "DailyCommit")
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                ReleaseAnswer.Latest(JSONObject(body).getString("tag_name"))
            } else {
                ReleaseAnswer.Refused
            }
        } finally {
            connection.disconnect()
        }
    }
}
