package com.example.maya

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** बैकग्राउंड में हमेशा सुनने वाली सर्विस। जगाने वाला शब्द: "माया" */
class MayaService : Service() {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val main = Handler(Looper.getMainLooper())
    private var voice: VoiceEngine? = null
    private lateinit var claude: ClaudeClient
    private val history = mutableListOf<Pair<String, String>>()
    private var awake = false
    private val wakeWords = listOf("माया", "maya")

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val n = Notification.Builder(this, "maya")
            .setContentTitle("माया सुन रही है")
            .setContentText("जगाने के लिए बोलिए: माया")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            } else {
                startForeground(1, n)
            }
        } catch (e: Exception) {
            // माइक की अनुमति न हो तो सर्विस बंद कर दो
            stopSelf()
            return
        }

        claude = ClaudeClient(this)
        if (KeyStore.getSetting(this, "memory", true)) history.addAll(MemoryStore.load(this))

        voice = VoiceEngine(
            this,
            onHeard = { handleHeard(it) },
            onFail = { code ->
                if (code == -1) stopSelf() else restartListening(1500)
            }
        )
        voice?.start()
        restartListening(1500)
    }

    private fun restartListening(delayMs: Long) {
        main.postDelayed({ voice?.listen() }, delayMs)
    }

    private fun handleHeard(text: String) {
        val useWake = KeyStore.getSetting(this, "wake_word", true)
        val lower = text.lowercase()
        val hasWake = wakeWords.any { lower.contains(it) }

        if (useWake && !awake && !hasWake) {
            restartListening(300)
            return
        }

        var cleaned = text
        wakeWords.forEach { cleaned = cleaned.replace(it, "", ignoreCase = true) }
        cleaned = cleaned.trim().trim(',', '.', '।')

        if (cleaned.isBlank()) {
            awake = true
            voice?.speak("जी, बोलिए") { restartListening(300) }
            return
        }

        scope.launch {
            val reply = claude.ask(history, cleaned)
            awake = false
            voice?.speak(reply) { restartListening(500) }
        }
    }

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("maya", "माया", NotificationManager.IMPORTANCE_LOW)
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        scope.cancel()
        main.removeCallbacksAndMessages(null)
        voice?.stop()
        super.onDestroy()
    }
}
