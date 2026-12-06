package com.ms.mobileai
import android.app.*
import android.content.*
import android.os.*
import android.speech.*
import android.speech.tts.TextToSpeech
import java.util.*

class AssistantService : Service(), RecognitionListener {
    private var sr: SpeechRecognizer? = null; private var tts: TextToSpeech? = null
    private val h = Handler(Looper.getMainLooper())
    private val wake = listOf("hey ms", "हे एमएस", "हे एम एस", "hey m s", "ms mobile")
    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("ms", "MS MOBILE AI", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, Notification.Builder(this, "ms").setContentTitle("MS MOBILE AI").setContentText("सुन रहा हूं: बोलो \"Hey MS\"").setSmallIcon(android.R.drawable.ic_btn_speak_now).build())
        val hi = P.get(this).getString("lang", "hi") == "hi"
        tts = TextToSpeech(this) { tts?.language = if (hi) Locale("hi", "IN") else Locale("en", "IN") }
        sr = SpeechRecognizer.createSpeechRecognizer(this).also { it.setRecognitionListener(this) }
        listen(); return START_STICKY
    }
    private fun listen() = h.post {
        val hi = P.get(this).getString("lang", "hi") == "hi"
        sr?.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (hi) "hi-IN" else "en-IN"))
    }
    override fun onResults(r: Bundle?) {
        val t = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.lowercase() ?: ""
        wake.firstOrNull { t.contains(it) }?.let { w -> val cmd = t.substringAfter(w).trim()
            if (cmd.isNotEmpty()) Brain.run(this, cmd) { s -> tts?.speak(s, TextToSpeech.QUEUE_ADD, null, "ms") } else tts?.speak("हां, बोलो", TextToSpeech.QUEUE_FLUSH, null, "ms") }
        h.postDelayed({ listen() }, 800)
    }
    override fun onError(e: Int) { h.postDelayed({ listen() }, 1200) }
    override fun onDestroy() { sr?.destroy(); tts?.shutdown(); super.onDestroy() }
    override fun onReadyForSpeech(p: Bundle?) {}; override fun onBeginningOfSpeech() {}; override fun onRmsChanged(v: Float) {}
    override fun onBufferReceived(b: ByteArray?) {}; override fun onEndOfSpeech() {}; override fun onPartialResults(p: Bundle?) {}; override fun onEvent(t: Int, p: Bundle?) {}
}
