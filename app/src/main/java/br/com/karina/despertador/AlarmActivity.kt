package br.com.karina.despertador

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

/**
 * Full-screen alarm screen. Shows the current time very large and asks
 * simple math problems on a numeric keypad. The alarm only stops after
 * [Prefs.numProblems] correct answers in a row. No snooze, no dismiss,
 * and the back button does nothing.
 */
class AlarmActivity : Activity() {

    private lateinit var clockText: TextView
    private lateinit var problemText: TextView
    private lateinit var answerText: TextView
    private lateinit var progressText: TextView
    private lateinit var feedbackText: TextView

    private var streak = 0
    private var answer = ""
    private var expected = 0

    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockRunnable = object : Runnable {
        override fun run() {
            clockText.text = SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date())
            clockHandler.postDelayed(this, 1_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        )
        setContentView(R.layout.activity_alarm)

        clockText = findViewById(R.id.clockText)
        problemText = findViewById(R.id.problemText)
        answerText = findViewById(R.id.answerText)
        progressText = findViewById(R.id.progressText)
        feedbackText = findViewById(R.id.feedbackText)

        clockHandler.post(clockRunnable)

        val keys = listOf(
            R.id.key1 to "1", R.id.key2 to "2", R.id.key3 to "3",
            R.id.key4 to "4", R.id.key5 to "5", R.id.key6 to "6",
            R.id.key7 to "7", R.id.key8 to "8", R.id.key9 to "9",
            R.id.key0 to "0"
        )
        for ((id, digit) in keys) {
            findViewById<Button>(id).setOnClickListener { appendDigit(digit) }
        }
        findViewById<Button>(R.id.keyBack).setOnClickListener {
            if (answer.isNotEmpty()) {
                answer = answer.dropLast(1)
                renderAnswer()
            }
        }
        findViewById<Button>(R.id.keyOk).setOnClickListener { checkAnswer() }

        updateProgress()
        newProblem()
    }

    override fun onDestroy() {
        clockHandler.removeCallbacks(clockRunnable)
        super.onDestroy()
    }

    /** Back button must not dismiss the alarm. */
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        // Do nothing on purpose.
    }

    private fun appendDigit(digit: String) {
        if (answer.length < 4) {
            answer += digit
            renderAnswer()
        }
    }

    private fun renderAnswer() {
        answerText.text = if (answer.isEmpty()) "?" else answer
    }

    private fun updateProgress() {
        progressText.text = "Acertos seguidos: $streak de ${Prefs.numProblems}"
    }

    private fun newProblem() {
        val (text, result) = makeProblem(Prefs.difficulty)
        problemText.text = text
        expected = result
        answer = ""
        renderAnswer()
    }

    private fun checkAnswer() {
        if (answer.isEmpty()) return
        val given = answer.toIntOrNull()
        if (given != null && given == expected) {
            streak++
            updateProgress()
            if (streak >= Prefs.numProblems) {
                dismissAlarm()
            } else {
                feedbackText.text = "Certo! Falta(m) ${Prefs.numProblems - streak}."
                newProblem()
            }
        } else {
            // Wrong: the streak restarts and the alarm keeps ringing.
            streak = 0
            updateProgress()
            feedbackText.text = "Errou — nova conta! O alarme continua tocando."
            newProblem()
        }
    }

    private fun dismissAlarm() {
        val stop = Intent(this, AlarmService::class.java).apply {
            action = AlarmService.ACTION_STOP
        }
        startService(stop)
        finish()
    }

    companion object {
        /** Fácil: somas até 50. Médio: somas ou subtrações até 100. */
        fun makeProblem(difficulty: Int): Pair<String, Int> {
            return if (difficulty == 0) {
                val a = Random.nextInt(2, 49)
                val b = Random.nextInt(2, 51 - a)
                "$a + $b = ?" to (a + b)
            } else {
                if (Random.nextBoolean()) {
                    val a = Random.nextInt(2, 99)
                    val b = Random.nextInt(2, 101 - a)
                    "$a + $b = ?" to (a + b)
                } else {
                    val a = Random.nextInt(11, 100)
                    val b = Random.nextInt(2, a)
                    "$a - $b = ?" to (a - b)
                }
            }
        }
    }
}
