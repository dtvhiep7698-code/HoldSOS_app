package expo.modules.callspeaker

import android.util.Log
import java.time.LocalTime
import java.time.format.DateTimeFormatter

object SessionLog {
  private const val TAG = "HoldSOS"
  private const val MAX_LINES = 300
  private val format = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")
  private val lines = ArrayDeque<String>()

  @Volatile
  var onChange: (() -> Unit)? = null

  fun add(message: String) {
    Log.i(TAG, message)
    synchronized(lines) {
      lines.addLast("${LocalTime.now().format(format)}  $message")
      while (lines.size > MAX_LINES) lines.removeFirst()
    }
    onChange?.invoke()
  }

  fun snapshot(): List<String> = synchronized(lines) { lines.toList() }
}
