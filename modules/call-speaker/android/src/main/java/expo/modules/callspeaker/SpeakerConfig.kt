package expo.modules.callspeaker

data class SpeakerConfig(
  val firstDelayMs: Long = 6_000,
  val silenceMs: Long = 12_000,
  val maxRounds: Int = 4,
  val retryMs: Long = 2_000,
  val waitForCallMs: Long = 5 * 60_000,
  val pollMs: Long = 300,
  val endConfirmations: Int = 2,
  val speechRate: Float = 0.9f
)
