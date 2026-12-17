package dev.keel.foundation.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

/** A scheduled notice: what it shows and at what instant ([atMillis], phone clock). */
internal data class LocalAlarm(val group: String, val title: String, val body: String, val link: String?, val atMillis: Long)

/**
 * The alarms for local notices. Each group keeps its list on the phone (`keel.scheduled-notices`) because Android
 * deletes alarms on reboot: [LocalAlarmRestorer] sets them again. With the "Alarms & reminders" permission they fire
 * at the exact time (`setExactAndAllowWhileIdle`); without it, Android may delay them by a few minutes.
 */
internal object LocalAlarms {
    private const val PREFS = "keel.scheduled-notices"

    fun canBeExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    /** Removes [group]'s alarms and schedules [alarms] (already without the past ones). */
    fun replace(context: Context, group: String, alarms: List<LocalAlarm>) {
        val manager = context.getSystemService(AlarmManager::class.java)
        for (i in 0 until LocalNotifier.MAX_PER_GROUP) {
            pending(context, group, i, null, PendingIntent.FLAG_NO_CREATE)?.let {
                manager.cancel(it)
                it.cancel()
            }
        }
        prefs(context).edit().putString(group, JSONArray(alarms.map { it.toJson() }).toString()).apply()
        alarms.forEachIndexed { i, alarm -> schedule(context, manager, i, alarm) }
    }

    /** Sets again the ones that have not fired (on phone reboot, on app update or when the permission is granted). */
    fun restore(context: Context) {
        val now = System.currentTimeMillis()
        prefs(context).all.keys.forEach { group ->
            replace(context, group, read(context, group).filter { it.atMillis > now })
        }
    }

    private fun schedule(context: Context, manager: AlarmManager, index: Int, alarm: LocalAlarm) {
        val intent = pending(context, alarm.group, index, alarm, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        if (canBeExact(context)) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alarm.atMillis, intent)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alarm.atMillis, intent)
        }
    }

    /** Alarm [index] of [group]: the action tells them apart (extras do not count for Android). */
    private fun pending(context: Context, group: String, index: Int, alarm: LocalAlarm?, flags: Int): PendingIntent? {
        val intent = Intent(context, LocalAlarmReceiver::class.java).setAction("keel.notice.$group.$index")
        alarm?.let {
            intent.putExtra(KEY_GROUP, it.group).putExtra(KEY_TITLE, it.title).putExtra(KEY_BODY, it.body).putExtra(KEY_LINK, it.link)
        }
        return PendingIntent.getBroadcast(context, "$group.$index".hashCode(), intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun read(context: Context, group: String): List<LocalAlarm> = runCatching {
        val array = JSONArray(prefs(context).getString(group, "[]"))
        (0 until array.length()).map { array.getJSONObject(it).toAlarm(group) }
    }.getOrDefault(emptyList())

    private fun LocalAlarm.toJson() = JSONObject().put("title", title).put("body", body).put("link", link).put("at", atMillis)

    private fun JSONObject.toAlarm(group: String) =
        LocalAlarm(group, getString("title"), getString("body"), optString("link").takeIf { has("link") && it.isNotBlank() }, getLong("at"))

    const val KEY_GROUP = "group"
    const val KEY_TITLE = "title"
    const val KEY_BODY = "body"
    const val KEY_LINK = "link"
}

/** An alarm fires: it shows its notice. */
class LocalAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val group = intent.getStringExtra(LocalAlarms.KEY_GROUP) ?: return
        postNotification(
            context,
            group = group,
            title = intent.getStringExtra(LocalAlarms.KEY_TITLE).orEmpty(),
            body = intent.getStringExtra(LocalAlarms.KEY_BODY).orEmpty(),
            channel = channelOf(group),
            link = intent.getStringExtra(LocalAlarms.KEY_LINK),
        )
    }
}

/** Phone reboot, app updated or exact-time permission granted: sets the pending alarms again. */
class LocalAlarmRestorer : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        LocalAlarms.restore(context)
    }
}
