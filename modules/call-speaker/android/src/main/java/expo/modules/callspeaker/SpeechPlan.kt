package expo.modules.callspeaker

enum class PlanAction { NONE, SPEAK, END }

class SpeechPlan(private val config: SpeakerConfig, private val createdAt: Long) {
  var callDetected = false
    private set
  var rounds = 0
    private set
  private var repeating = true
  private var nextAt = Long.MAX_VALUE
  private var idleReads = 0

  fun onTick(now: Long, inCall: Boolean, speaking: Boolean): PlanAction {
    if (!callDetected) {
      if (inCall) {
        callDetected = true
        nextAt = now + config.firstDelayMs
      } else if (!speaking && now - createdAt >= config.waitForCallMs) {
        return PlanAction.END
      }
      return PlanAction.NONE
    }
    if (!inCall) {
      idleReads += 1
      return if (idleReads >= config.endConfirmations) PlanAction.END else PlanAction.NONE
    }
    idleReads = 0
    if (!repeating || speaking || rounds >= config.maxRounds || now < nextAt) return PlanAction.NONE
    rounds += 1
    nextAt = Long.MAX_VALUE
    return PlanAction.SPEAK
  }

  fun onSpeechFinished(now: Long) {
    if (callDetected) nextAt = now + config.silenceMs
  }

  fun onRoundFailed(now: Long) {
    rounds = maxOf(0, rounds - 1)
    nextAt = now + config.retryMs
  }

  fun stopRepeating() {
    repeating = false
  }
}
