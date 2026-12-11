package com.nexus.assistant.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.nexus.assistant.MainActivity
import com.nexus.assistant.domain.SmartCommands
import com.nexus.assistant.domain.CommandResult
import com.nexus.assistant.settings.NexusSettings
import com.nexus.assistant.settings.SettingsStore
import com.nexus.assistant.voice.TtsManager
import com.nexus.assistant.voice.VoskModel
import com.nexus.assistant.voice.WakeWordDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class WakeService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var recognizer: SpeechRecognizer? = null
    private var overlay: NexusOverlay? = null
    private var tts: TtsManager? = null
    private var vosk: WakeWordDetector? = null
    private var executor: SmartCommands? = null
    private var settings = NexusSettings()

    private var active = false
    private var commandMode = false
    private var awaitingSpeech = false
    private var speaking = false
    private var errors = 0

    private val listenRunnable = Runnable { listen() }

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!active) return
            if (canListen()) {
                if (recognizer == null) scheduleListen(500)
            } else {
                handler.removeCallbacksAndMessages(null)
                commandMode = false
                awaitingSpeech = false
                releaseRecognizer()
                overlay?.hideNow()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        executor = SmartCommands(this)
        overlay = NexusOverlay(this)
        tts = TtsManager(this) { s -> onSpeakingChanged(s) }
        createChannel()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(stateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(stateReceiver, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            goForeground()
        } catch (e: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        isRunning = true
        active = true
        scope.launch {
            settings = SettingsStore(applicationContext).settings.first()
            listen()
        }
        return START_NOT_STICKY
    }

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "NEXUS: фоновый режим", NotificationManager.IMPORTANCE_LOW)
        )
    }

    private fun goForeground() {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, WakeService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("NEXUS: микрофон включён")
            .setContentText("Скажите «Нексус». Детектор: " + (if (WakePrefs.useVosk(this) && VoskModel.isReady(this)) "офлайн" else "Google, будут щелчки") + ". Нажмите «Остановить» для выключения.")
            .setOngoing(true)
            .setContentIntent(open)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel, "Остановить", stop
                ).build()
            )
            .build()
        if (Build.VERSION.SDK_INT >= 30) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun isCharging(): Boolean =
        getSystemService(BatteryManager::class.java).isCharging

    private fun canListen(): Boolean {
        if (!active || appVisible) return false
        val pm = getSystemService(PowerManager::class.java)
        if (pm.isInteractive) return true
        if (!WakePrefs.offListen(this)) return false
        return !WakePrefs.chargeOnly(this) || isCharging()
    }

    fun onAppVisibilityChanged(visible: Boolean) {
        if (!active) return
        if (visible) {
            handler.removeCallbacksAndMessages(null)
            commandMode = false
            releaseRecognizer()
            overlay?.hideNow()
        } else {
            scheduleListen(500)
        }
    }

    private fun title(): String = settings.assistantName.uppercase()

    private fun variants(): List<String> {
        val base = listOf("нексус", "nexus", "нэксус", "нексис", "нэкс", "некс", "нексас", "нэксис")
        val custom = settings.wakePhrase.trim().lowercase()
        return if (custom.length >= 3) base + custom else base
    }

    private fun findWake(text: String): Int? {
        val t = text.lowercase()
        var end: Int? = null
        var bestStart = Int.MAX_VALUE
        for (v in variants()) {
            val i = t.indexOf(v)
            if (i >= 0 && i < bestStart) {
                bestStart = i
                end = i + v.length
            }
        }
        return end
    }

    private fun scheduleListen(delayMs: Long) {
        handler.removeCallbacks(listenRunnable)
        handler.postDelayed(listenRunnable, delayMs)
    }

    private fun listen() {
        if (!active) return
        releaseRecognizer()
        if (!canListen() || speaking) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            stopSelf()
            return
        }
        val r = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer = r
        r.setRecognitionListener(listener)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, isCharging())
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
        try {
            r.startListening(intent)
        } catch (e: Exception) {
            scheduleListen(2000)
        }
    }

    private fun releaseRecognizer() {
        vosk?.stop()
        val r = recognizer
        recognizer = null
        if (r != null) {
            try {
                r.cancel()
                r.destroy()
            } catch (e: Exception) {
            }
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onPartialResults(partialResults: Bundle?) {
            if (commandMode) return
            val text = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull() ?: return
            if (findWake(text) != null) {
                overlay?.show(title(), "Слушаю…")
            }
        }

        override fun onResults(results: Bundle?) {
            val list = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: ArrayList<String>()
            errors = 0
            handleResults(list)
        }

        override fun onError(error: Int) {
            handleError(error)
        }
    }

    private fun handleResults(list: List<String>) {
        if (!commandMode) {
            for (text in list) {
                val end = findWake(text)
                if (end != null) {
                    val rest = text.substring(end).trim().trimStart(',', '.', '!', ' ').trim()
                    if (rest.isEmpty()) {
                        startCommandMode()
                    } else {
                        process(rest)
                    }
                    return
                }
            }
            overlay?.hide()
            scheduleListen(300)
        } else {
            commandMode = false
            val text = list.firstOrNull() ?: ""
            if (text.isBlank()) {
                overlay?.show(title(), "Не расслышал")
                finishInteraction(1200)
                return
            }
            val end = findWake(text)
            val cmd = if (end != null) text.substring(end).trim().ifEmpty { text } else text
            process(cmd)
        }
    }

    private fun handleError(error: Int) {
        handler.post { releaseRecognizer() }
        when (error) {
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> stopSelf()
            SpeechRecognizer.ERROR_NO_MATCH,
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                if (commandMode) {
                    commandMode = false
                    overlay?.show(title(), "Не расслышал")
                    finishInteraction(1200)
                } else {
                    overlay?.hide()
                    scheduleListen(300)
                }
            }
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> scheduleListen(1000)
            else -> {
                errors++
                scheduleListen(if (errors > 8) 8000L else 1500L)
            }
        }
    }

    private fun startCommandMode() {
        commandMode = true
        overlay?.show(title(), "Слушаю вас…")
        scheduleListen(100)
    }

    private fun process(command: String) {
        commandMode = false
        handler.post { releaseRecognizer() }
        overlay?.show(title(), "«" + command.take(40) + "»")
        val result = try {
            executor?.handle(command)
        } catch (e: Exception) {
            null
        }
        val reply = result
            ?: CommandResult("Не понял. Скажите «что ты умеешь», чтобы услышать команды.")
        overlay?.show(title(), reply.text.take(56))
        if (reply.speak && settings.speakReplies) {
            awaitingSpeech = true
            val ok = tts?.speak(reply.text, settings.speechRate) ?: false
            if (!ok) {
                awaitingSpeech = false
                finishInteraction(2500)
            } else {
                handler.postDelayed({
                    if (awaitingSpeech) {
                        awaitingSpeech = false
                        speaking = false
                        finishInteraction(0)
                    }
                }, 15000)
            }
        } else {
            finishInteraction(if (reply.speak) 2500L else 1200L)
        }
    }

    private fun onSpeakingChanged(s: Boolean) {
        if (!active) return
        speaking = s
        if (!s && awaitingSpeech) {
            awaitingSpeech = false
            finishInteraction(900)
        }
    }

    private fun finishInteraction(delayMs: Long) {
        handler.postDelayed({
            if (active) {
                overlay?.hide()
                scheduleListen(400)
            }
        }, delayMs)
    }

    override fun onDestroy() {
        active = false
        isRunning = false
        instance = null
        try {
            unregisterReceiver(stateReceiver)
        } catch (e: Exception) {
        }
        handler.removeCallbacksAndMessages(null)
        releaseRecognizer()
        overlay?.hideNow()
        tts?.shutdown()
        vosk?.release()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.nexus.assistant.STOP_WAKE"
        private const val CHANNEL_ID = "nexus_wake"
        private const val NOTIF_ID = 1001

        @Volatile
        var isRunning = false

        @Volatile
        var appVisible = false

        @Volatile
        var instance: WakeService? = null
    }
}
