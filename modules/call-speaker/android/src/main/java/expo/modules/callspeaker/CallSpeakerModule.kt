package expo.modules.callspeaker

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.telephony.TelephonyManager
import expo.modules.kotlin.exception.Exceptions
import expo.modules.kotlin.functions.Queues
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition

class CallSpeakerModule : Module() {
  private val context: Context
    get() = appContext.reactContext ?: throw Exceptions.ReactContextLost()

  override fun definition() = ModuleDefinition {
    Name("CallSpeaker")

    Events("onChange")

    OnCreate {
      SessionLog.onChange = { runCatching { sendEvent("onChange", snapshot()) } }
    }

    OnDestroy {
      SessionLog.onChange = null
    }

    OnActivityEntersForeground {
      SessionLog.add("app: visible")
    }

    OnActivityEntersBackground {
      SessionLog.add("app: hidden")
    }

    Function("getSnapshot") {
      snapshot()
    }

    AsyncFunction("startCall") { number: String, text: String, usage: String, autoSpeaker: Boolean ->
      val safeNumber = PhoneGuard.requireSafe(number, ::isEmergencyNumber)
      SessionLog.add("start: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}, usage=$usage, autoSpeaker=$autoSpeaker")
      runCatching { CallSpeakerService.startForCall(context, text, usage, autoSpeaker) }
        .onFailure { SessionLog.add("service: could not start (${it.javaClass.simpleName})") }
      openDialer(safeNumber)
    }.runOnQueue(Queues.MAIN)

    AsyncFunction("speakNow") { text: String, usage: String ->
      CallSpeakerService.current?.speakNow() ?: CallSpeakerService.startPreview(context, text, usage)
    }.runOnQueue(Queues.MAIN)

    AsyncFunction("stopSpeaking") {
      CallSpeakerService.current?.stopSpeaking()
      Unit
    }.runOnQueue(Queues.MAIN)
  }

  private fun snapshot() = mapOf("log" to SessionLog.snapshot())

  private fun openDialer(number: String) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
    try {
      appContext.throwingActivity.startActivity(intent)
      SessionLog.add("dialer: opened")
    } catch (error: Exception) {
      SessionLog.add("dialer: could not open (${error.javaClass.simpleName})")
      CallSpeakerService.current?.stopSelf()
      context.stopService(Intent(context, CallSpeakerService::class.java))
      throw error
    }
  }

  private fun isEmergencyNumber(number: String): Boolean = try {
    context.getSystemService(TelephonyManager::class.java).isEmergencyNumber(number)
  } catch (error: RuntimeException) {
    false
  }
}
