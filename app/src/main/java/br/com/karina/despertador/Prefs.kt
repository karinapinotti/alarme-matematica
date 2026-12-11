package br.com.karina.despertador

import android.content.Context

/** Simple persistence for the single alarm and its settings. */
object Prefs {
    private const val NAME = "despertador"
    private const val KEY_HOUR = "hour"
    private const val KEY_MINUTE = "minute"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_NUM_PROBLEMS = "num_problems"
    private const val KEY_DIFFICULTY = "difficulty" // 0 = Fácil, 1 = Médio
    private const val KEY_VOICE = "voice"
    private const val KEY_RINGING = "ringing"

    private fun prefs(context: Context) =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    var hour: Int
        get() = prefs(App.instance).getInt(KEY_HOUR, 7)
        set(v) = prefs(App.instance).edit().putInt(KEY_HOUR, v).apply()

    var minute: Int
        get() = prefs(App.instance).getInt(KEY_MINUTE, 0)
        set(v) = prefs(App.instance).edit().putInt(KEY_MINUTE, v).apply()

    var enabled: Boolean
        get() = prefs(App.instance).getBoolean(KEY_ENABLED, false)
        set(v) = prefs(App.instance).edit().putBoolean(KEY_ENABLED, v).apply()

    /** How many correct answers in a row are needed to stop the alarm (1..5). */
    var numProblems: Int
        get() = prefs(App.instance).getInt(KEY_NUM_PROBLEMS, 3).coerceIn(1, 5)
        set(v) = prefs(App.instance).edit().putInt(KEY_NUM_PROBLEMS, v.coerceIn(1, 5)).apply()

    var difficulty: Int
        get() = prefs(App.instance).getInt(KEY_DIFFICULTY, 0).coerceIn(0, 1)
        set(v) = prefs(App.instance).edit().putInt(KEY_DIFFICULTY, v.coerceIn(0, 1)).apply()

    var voiceOn: Boolean
        get() = prefs(App.instance).getBoolean(KEY_VOICE, true)
        set(v) = prefs(App.instance).edit().putBoolean(KEY_VOICE, v).apply()

    /** True while the alarm is ringing (used to resume if the service is killed). */
    var ringing: Boolean
        get() = prefs(App.instance).getBoolean(KEY_RINGING, false)
        set(v) = prefs(App.instance).edit().putBoolean(KEY_RINGING, v).apply()
}
