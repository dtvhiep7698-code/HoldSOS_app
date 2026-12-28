package expo.modules.callspeaker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

class CallSpeakerService : Service() {
  private val config = SpeakerConfig()
  private val handler = Handler(Looper.getMainLooper())
  private lateinit var audio: AudioManager
  private var speaker: LocationSpeaker? = null
  private var plan: SpeechPlan? = null
  private var text = ""
  private var usage = SpeechUsage.ALARM
  private var autoSpeaker = false
  private var speakWhenReady = false
  private var lastMode = Int.MIN_VALUE

  private val poll = object : Runnable {
    override fun run() {
      if (tick()) handler.postDelayed(this, config.pollMs)
    }
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    audio = getSystemService(AudioManager::class.java)
    current = this
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_CALL -> begin(intent, withCall = true)
      ACTION_PREVIEW -> begin(intent, withCall = false)
      ACTION_SPEAK -> speakNow()
      ACTION_STOP -> stopSpeaking()
      else -> stopSelf()
    }
    return START_NOT_STICKY
  }

  private fun begin(intent: Intent, withCall: Boolean) {
    handler.removeCallbacks(poll)
    speaker?.close()
    text = intent.getStringExtra(EXTRA_TEXT).orEmpty()
    usage = SpeechUsage.parse(intent.getStringExtra(EXTRA_USAGE))
    autoSpeaker = intent.getBooleanExtra(EXTRA_AUTO_SPEAKER, false)
    lastMode = Int.MIN_VALUE
    speakWhenReady = !withCall
    plan = if (withCall) SpeechPlan(config, SystemClock.elapsedRealtime()) else null
    showNotification()
    SessionLog.add("audio: usage=$usage volume=${audio.getStreamVolume(usage.stream)}/${audio.getStreamMaxVolume(usage.stream)}")
    speaker = LocationSpeaker(this, usage, config.speechRate, ::onSpeakerReady, ::onSpeechFinished)
    if (withCall) handler.post(poll)
  }

  private fun showNotification() {
    val manager = getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
      NotificationChannel(CHANNEL_ID, "Đọc vị trí", NotificationManager.IMPORTANCE_HIGH).apply {
        setSound(null, null)
        enableVibration(false)
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
      }
    )
    val open = packageManager.getLaunchIntentForPackage(packageName)?.let {
      PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE)
    }
    val notification = NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
      .setContentTitle("HoldSOS Test")
      .setContentText(text)
      .setStyle(NotificationCompat.BigTextStyle().bigText(text))
      .setContentIntent(open)
      .setOngoing(true)
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_SERVICE)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
      .addAction(android.R.drawable.ic_lock_silent_mode_off, "Đọc ngay", action(ACTION_SPEAK, 1))
      .addAction(android.R.drawable.ic_lock_silent_mode, "Dừng đọc", action(ACTION_STOP, 2))
      .build()
    val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
    } else {
      0
    }
    ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
  }

  private fun action(name: String, requestCode: Int): PendingIntent = PendingIntent.getService(
    this,
    requestCode,
    Intent(this, CallSpeakerService::class.java).setAction(name),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
  )

  private fun tick(): Boolean {
    val currentPlan = plan ?: return false
    val mode = audio.mode
    if (mode != lastMode) {
      lastMode = mode
      SessionLog.add("audio: mode=${modeName(mode)}")
    }
    val inCall = mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION
    val knewCall = currentPlan.callDetected
    val now = SystemClock.elapsedRealtime()
    val action = currentPlan.onTick(now, inCall, speaker?.speaking == true)
    if (!knewCall && currentPlan.callDetected) {
      SessionLog.add("call: detected, first reading in ${config.firstDelayMs / 1000}s")
      if (autoSpeaker) turnOnLoudspeaker()
      logRoute()
      handler.postDelayed(::logRoute, ROUTE_CHECK_MS)
    }
    when (action) {
      PlanAction.NONE -> Unit
      PlanAction.SPEAK -> {
        SessionLog.add("speech: automatic round ${currentPlan.rounds}/${config.maxRounds}")
        if (speaker?.speak(text) != true) {
          SessionLog.add("speech: not accepted, retrying")
          currentPlan.onRoundFailed(now)
        }
      }
      PlanAction.END -> {
        SessionLog.add(if (currentPlan.callDetected) "call: ended, reading stopped" else "call: none detected, giving up")
        finishSession()
        return false
      }
    }
    return true
  }

  private fun turnOnLoudspeaker() {
    val device = audio.availableCommunicationDevices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
    val accepted = device != null && runCatching { audio.setCommunicationDevice(device) }.getOrDefault(false)
    SessionLog.add("loudspeaker: request accepted=$accepted")
  }

  private fun logRoute() {
    val name = when (audio.communicationDevice?.type) {
      AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "earpiece"
      AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "loudspeaker"
      AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_BLE_HEADSET -> "bluetooth"
      null -> "unknown"
      else -> "other"
    }
    SessionLog.add("audio: call route=$name")
  }

  private fun onSpeakerReady(ready: Boolean) {
    if (!speakWhenReady) return
    speakWhenReady = false
    if (ready) speakNow() else if (plan == null) finishSession()
  }

  private fun onSpeechFinished(completed: Boolean) {
    SessionLog.add(if (completed) "speech: finished" else "speech: interrupted or failed")
    plan?.onSpeechFinished(SystemClock.elapsedRealtime()) ?: finishSession()
  }

  fun speakNow() {
    val activeSpeaker = speaker ?: return stopSelf()
    if (!activeSpeaker.ready) {
      SessionLog.add("speech: requested before the voice was ready")
      speakWhenReady = true
      return
    }
    SessionLog.add("speech: manual reading")
    if (!activeSpeaker.speak(text)) {
      SessionLog.add("speech: not accepted")
      if (plan == null) finishSession()
    }
  }

  fun stopSpeaking() {
    SessionLog.add("speech: stopped by user")
    speakWhenReady = false
    plan?.stopRepeating()
    speaker?.stop()
    if (plan == null) finishSession()
  }

  private fun finishSession() {
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  override fun onDestroy() {
    handler.removeCallbacksAndMessages(null)
    speaker?.close()
    speaker = null
    if (autoSpeaker) audio.clearCommunicationDevice()
    if (current === this) current = null
    SessionLog.add("service: stopped")
    super.onDestroy()
  }

  companion object {
    private const val CHANNEL_ID = "location-speech"
    private const val NOTIFICATION_ID = 1
    private const val ROUTE_CHECK_MS = 2_000L
    private const val ACTION_CALL = "expo.modules.callspeaker.CALL"
    private const val ACTION_PREVIEW = "expo.modules.callspeaker.PREVIEW"
    private const val ACTION_SPEAK = "expo.modules.callspeaker.SPEAK"
    private const val ACTION_STOP = "expo.modules.callspeaker.STOP"
    private const val EXTRA_TEXT = "text"
    private const val EXTRA_USAGE = "usage"
    private const val EXTRA_AUTO_SPEAKER = "autoSpeaker"

    @Volatile
    var current: CallSpeakerService? = null
      private set

    fun startForCall(context: Context, text: String, usage: String, autoSpeaker: Boolean) =
      start(context, ACTION_CALL, text, usage, autoSpeaker)

    fun startPreview(context: Context, text: String, usage: String) =
      start(context, ACTION_PREVIEW, text, usage, false)

    private fun start(context: Context, action: String, text: String, usage: String, autoSpeaker: Boolean) {
      ContextCompat.startForegroundService(
        context,
        Intent(context, CallSpeakerService::class.java)
          .setAction(action)
          .putExtra(EXTRA_TEXT, text)
          .putExtra(EXTRA_USAGE, usage)
          .putExtra(EXTRA_AUTO_SPEAKER, autoSpeaker)
      )
    }

    private fun modeName(mode: Int) = when (mode) {
      AudioManager.MODE_NORMAL -> "NORMAL"
      AudioManager.MODE_RINGTONE -> "RINGTONE"
      AudioManager.MODE_IN_CALL -> "IN_CALL"
      AudioManager.MODE_IN_COMMUNICATION -> "IN_COMMUNICATION"
      else -> mode.toString()
    }
  }
}
