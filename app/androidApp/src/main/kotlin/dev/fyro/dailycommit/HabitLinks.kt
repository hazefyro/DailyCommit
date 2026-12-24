package dev.fyro.dailycommit

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import kotlin.uuid.Uuid

private const val HABIT_URI = "dailycommit://habit/"

/** What a tapped reminder or widget opens. */
internal val Intent.habitLink: HabitLink?
    get() {
        val path = dataString?.takeIf { it.startsWith(HABIT_URI) }?.removePrefix(HABIT_URI) ?: return null
        val habitId = Uuid.parseOrNull(path.substringBefore('/'))
        val page = HabitLinkPage.entries.firstOrNull { it.name == path.substringAfter('/', missingDelimiterValue = "") }
        return habitId?.let { HabitLink(it, page ?: HabitLinkPage.DETAILS) }
    }

internal fun Context.openHabitIntent(link: HabitLink): PendingIntent =
    PendingIntent.getActivity(
        this,
        0,
        // The data makes the intent of each link different.
        Intent(this, MainActivity::class.java)
            .setData("$HABIT_URI${link.habitId}/${link.page.name}".toUri())
            .setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            ),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
