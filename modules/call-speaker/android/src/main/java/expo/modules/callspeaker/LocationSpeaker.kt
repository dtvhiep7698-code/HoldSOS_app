package expo.modules.callspeaker

import android.content.Context
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

enum class SpeechUsage(val attribute: Int, val stream: Int) {
  ALARM(AudioAttributes.USAGE_ALARM, android.media.AudioManager.STREAM_ALARM),
  MEDIA(AudioAttributes.USAGE_MEDIA, android.media.AudioManager.STREAM_MUSIC),
  VOICE(AudioAttributes.USAGE_VOICE_COMMUNICATION, android.media.AudioManager.STREAM_VOICE_CALL);

  companion object {
    fun parse(value: String?): SpeechUsage = entries.firstOrNull { it.name.equals(value, true) } ?: ALARM
  }
}

class LocationSpeaker(
  context: Context,
  private val usage: SpeechUsage,
  private val rate: Float,
  private val onReady: (Boolean) -> Unit,
  private val onFinished: (Boolean) -> Unit
) {
  private val main = Handler(Looper.getMainLooper())
  private var sequence = 0
  private var currentId: String? = null
  private var closed = false
  var ready = false
    private set

  val speaking: Boolean
    get() = currentId != null

  private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
    main.post { configure(status) }
  }

  private fun configure(status: Int) {
    if (closed) return
    if (status != TextToSpeech.SUCCESS) {
      SessionLog.add("tts: engine failed to start ($status)")
      onReady(false)
      return
    }
    val result = tts.setLanguage(Locale.US)
    ready = result >= TextToSpeech.LANG_AVAILABLE
    tts.setSpeechRate(rate)
    tts.setAudioAttributes(
      AudioAttributes.Builder()
        .setUsage(usage.attribute)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    )
    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
      override fun onStart(utteranceId: String) {
        main.post { if (utteranceId == currentId) SessionLog.add("speech: audio started") }
      }

      override fun onDone(utteranceId: String) = finish(utteranceId, true)

      @Deprecated("Deprecated in Java")
      override fun onError(utteranceId: String) = finish(utteranceId, false)

      override fun onError(utteranceId: String, errorCode: Int) = finish(utteranceId, false)

      override fun onStop(utteranceId: String, interrupted: Boolean) = finish(utteranceId, false)
    })
    val voice = tts.voice
    SessionLog.add(
      "tts: ready=$ready engine=${tts.defaultEngine} voice=${voice?.name} online=${voice?.isNetworkConnectionRequired}"
    )
    onReady(ready)
  }

  private fun finish(utteranceId: String, completed: Boolean) {
    main.post {
      if (utteranceId != currentId) return@post
      currentId = null
      onFinished(completed)
    }
  }

  fun speak(text: String): Boolean {
    if (!ready) return false
    sequence += 1
    val id = "location-$sequence"
    currentId = id
    val accepted = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) == TextToSpeech.SUCCESS
    if (!accepted) currentId = null
    return accepted
  }

  fun stop() {
    currentId = null
    tts.stop()
  }

  fun close() {
    closed = true
    stop()
    tts.shutdown()
  }
}
