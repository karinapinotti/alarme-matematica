package br.com.karina.despertador

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

class App : Application() {
    companion object {
        lateinit var instance: App
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }
}

fun alarmPendingIntent(context: Context): PendingIntent {
    val intent = Intent(context, AlarmReceiver::class.java)
    return PendingIntent.getBroadcast(
        context, 0, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

/** Schedules the single daily alarm. Uses setAlarmClock: it fires even in Doze,
 *  shows the alarm icon in the status bar, and is the reliable path for alarm apps. */
object AlarmScheduler {
    fun schedule(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!Prefs.enabled) {
            am.cancel(alarmPendingIntent(context))
            return
        }
        val now = System.currentTimeMillis()
        val trigger = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, Prefs.hour)
            set(java.util.Calendar.MINUTE, Prefs.minute)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
            if (timeInMillis <= now) add(java.util.Calendar.DAY_OF_YEAR, 1)
        }
        val showIntent = PendingIntent.getActivity(
            context, 1, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val info = AlarmManager.AlarmClockInfo(trigger.timeInMillis, showIntent)
        am.setAlarmClock(info, alarmPendingIntent(context))
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(alarmPendingIntent(context))
    }
}
