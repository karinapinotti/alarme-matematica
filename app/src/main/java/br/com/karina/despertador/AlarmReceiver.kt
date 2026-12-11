package br.com.karina.despertador

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Fired by AlarmManager at the alarm time. Reschedules for tomorrow,
 *  then starts the ringing service and the full-screen alarm screen. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        // Daily repeat: schedule tomorrow's alarm right away.
        AlarmScheduler.schedule(context)

        val serviceIntent = Intent(context, AlarmService::class.java).apply {
            action = AlarmService.ACTION_START
        }
        context.startForegroundService(serviceIntent)

        // Try to bring the alarm screen up immediately (setAlarmClock delivery
        // gives the app a short window to launch an activity). If the system
        // blocks it, the service's full-screen notification opens it instead.
        try {
            val activityIntent = Intent(context, AlarmActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(activityIntent)
        } catch (e: Exception) {
            // Full-screen intent notification is the fallback; nothing to do here.
        }
    }
}

/** After reboot (or a clock/timezone change), put the daily alarm back. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (Prefs.enabled) AlarmScheduler.schedule(context)
    }
}
