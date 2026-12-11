package br.com.karina.despertador

import android.app.Activity
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.RadioGroup
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/**
 * Main screen: pick the alarm time, turn it on/off, and set how many math
 * problems (1-5), the difficulty, and whether the phone speaks the time.
 * Also shows the permissions the alarm needs to ring reliably, with
 * buttons that open each setting.
 */
class MainActivity : Activity() {

    private lateinit var timeText: TextView
    private lateinit var toggle: Switch
    private lateinit var problemsText: TextView
    private lateinit var difficultyGroup: RadioGroup
    private lateinit var voiceSwitch: Switch

    private lateinit var permNotifStatus: TextView
    private lateinit var permExactStatus: TextView
    private lateinit var permBatteryStatus: TextView
    private lateinit var permOverlayStatus: TextView
    private lateinit var permFullScreenStatus: TextView

    private val notifRequestCode = 1001

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == notifRequestCode) {
            refreshPermissions()
            if (grantResults.isEmpty() || grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(
                    this,
                    "Sem a permissão de notificações o alarme pode não aparecer na tela bloqueada.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        timeText = findViewById(R.id.timeText)
        toggle = findViewById(R.id.alarmToggle)
        problemsText = findViewById(R.id.problemsText)
        difficultyGroup = findViewById(R.id.difficultyGroup)
        voiceSwitch = findViewById(R.id.voiceSwitch)

        permNotifStatus = findViewById(R.id.permNotifStatus)
        permExactStatus = findViewById(R.id.permExactStatus)
        permBatteryStatus = findViewById(R.id.permBatteryStatus)
        permOverlayStatus = findViewById(R.id.permOverlayStatus)
        permFullScreenStatus = findViewById(R.id.permFullScreenStatus)

        findViewById<Button>(R.id.pickTimeButton).setOnClickListener { showTimePicker() }

        toggle.setOnCheckedChangeListener { _, checked ->
            Prefs.enabled = checked
            AlarmScheduler.schedule(this)
            refreshTime()
            Toast.makeText(
                this,
                if (checked) "Alarme ligado" else "Alarme desligado",
                Toast.LENGTH_SHORT
            ).show()
        }

        findViewById<Button>(R.id.problemsMinus).setOnClickListener {
            Prefs.numProblems = Prefs.numProblems - 1
            refreshProblems()
        }
        findViewById<Button>(R.id.problemsPlus).setOnClickListener {
            Prefs.numProblems = Prefs.numProblems + 1
            refreshProblems()
        }

        difficultyGroup.setOnCheckedChangeListener { _, checkedId ->
            Prefs.difficulty = if (checkedId == R.id.difficultyEasy) 0 else 1
        }

        voiceSwitch.setOnCheckedChangeListener { _, checked ->
            Prefs.voiceOn = checked
        }

        findViewById<Button>(R.id.permNotifButton).setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                requestPermissions(
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                    notifRequestCode
                )
            } else {
                openAppSettings()
            }
        }
        findViewById<Button>(R.id.permExactButton).setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            } else {
                openAppSettings()
            }
        }
        findViewById<Button>(R.id.permBatteryButton).setOnClickListener {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }
        findViewById<Button>(R.id.permOverlayButton).setOnClickListener {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }
        findViewById<Button>(R.id.permFullScreenButton).setOnClickListener {
            if (Build.VERSION.SDK_INT >= 34) {
                val intent = Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT").apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            } else {
                openAppSettings()
            }
        }

        refreshAll()
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
    }

    private fun refreshAll() {
        refreshTime()
        refreshProblems()
        difficultyGroup.check(
            if (Prefs.difficulty == 0) R.id.difficultyEasy else R.id.difficultyMedium
        )
        voiceSwitch.isChecked = Prefs.voiceOn
        toggle.isChecked = Prefs.enabled
        refreshPermissions()
    }

    private fun refreshTime() {
        val h = Prefs.hour
        val m = Prefs.minute
        timeText.text = String.format("%02d:%02d", h, m)
        findViewById<TextView>(R.id.statusText).text =
            if (Prefs.enabled) "Alarme ligado — toca todos os dias às ${timeText.text}"
            else "Alarme desligado"
    }

    private fun refreshProblems() {
        problemsText.text = Prefs.numProblems.toString()
    }

    private fun showTimePicker() {
        TimePickerDialog(
            this,
            { _, hour, minute ->
                Prefs.hour = hour
                Prefs.minute = minute
                AlarmScheduler.schedule(this)
                refreshTime()
            },
            Prefs.hour, Prefs.minute, true
        ).show()
    }

    private fun refreshPermissions() {
        val ok = "OK ✓"
        val missing = "Falta permitir"

        val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true
        permNotifStatus.text = "Notificações: " + if (notifOk) ok else missing

        val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val exactOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) am.canScheduleExactAlarms() else true
        permExactStatus.text = "Alarmes exatos: " + if (exactOk) ok else missing

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        permBatteryStatus.text = "Bateria sem restrição: " +
            if (pm.isIgnoringBatteryOptimizations(packageName)) ok else missing

        permOverlayStatus.text = "Aparecer sobre outros apps: " +
            if (Settings.canDrawOverlays(this)) ok else missing

        val fsOk = if (Build.VERSION.SDK_INT >= 34) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager
            nm.canUseFullScreenIntent()
        } else true
        permFullScreenStatus.text = "Alarme em tela cheia: " + if (fsOk) ok else missing
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
        }
        startActivity(intent)
    }
}
