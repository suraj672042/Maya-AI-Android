package com.example.maya

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * हिंदी में सुनना (SpeechRecognizer) और बोलना (TextToSpeech)।
 * सारे फ़ंक्शन मुख्य थ्रेड से बुलाइए।
 */
class VoiceEngine(
    private val ctx: Context,
    private val onHeard: (String) -> Unit,
    private val onPartial: (String) -> Unit = {},
    private val onFail: (Int) -> Unit = {}
) {
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingDone: (() -> Unit)? = null
    private val hindi = Locale("hi", "IN")
    private val main = Handler(Looper.getMainLooper())

    fun start() {
        tts = TextToSpeech(ctx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.setLanguage(hindi)
                tts?.setPitch(1.15f)
                tts?.setSpeechRate(0.95f)
                pickFemaleVoice()
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        finishSpeech()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        finishSpeech()
                    }
                })
                ttsReady = true
            }
        }
    }

    private fun pickFemaleVoice() {
        if (!KeyStore.getSetting(ctx, "female_voice", true)) return
        val voices = tts?.voices ?: return
        val hi = voices.filter { it.locale.language == "hi" }
        val female = hi.firstOrNull {
            it.name.contains("female", ignoreCase = true) ||
                it.name.contains("hif", ignoreCase = true) ||
                it.name.contains("-hia-", ignoreCase = true)
        } ?: hi.firstOrNull()
        if (female != null) tts?.setVoice(female)
    }

    private fun finishSpeech() {
        main.post {
            val cb = pendingDone
            pendingDone = null
            cb?.invoke()
        }
    }

    fun listen() {
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            onFail(-1)
            return
        }
        recognizer?.destroy()
        val r = SpeechRecognizer.createSpeechRecognizer(ctx)
        r.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = list?.firstOrNull { it.isNotBlank() }.orEmpty()
                if (text.isNotBlank()) {
                    onHeard(text)
                } else {
                    onFail(SpeechRecognizer.ERROR_NO_MATCH)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.let { onPartial(it) }
            }

            override fun onError(error: Int) {
                onFail(error)
            }

            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer = r

        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
        }
        r.startListening(i)
    }

    fun speak(text: String, onDone: (() -> Unit)? = null) {
        if (!ttsReady) {
            onDone?.let { cb -> main.post { cb() } }
            return
        }
        pendingDone = onDone
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "maya")
    }

    fun stop() {
        recognizer?.destroy()
        recognizer = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        ttsReady = false
        pendingDone = null
    }
}
