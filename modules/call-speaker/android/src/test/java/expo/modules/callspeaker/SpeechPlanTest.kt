package expo.modules.callspeaker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechPlanTest {
  private val config = SpeakerConfig()

  private fun inCallPlan() = SpeechPlan(config, 0).also { it.onTick(0, inCall = true, speaking = false) }

  @Test
  fun waitsSixSecondsAfterTheCallIsDetected() {
    val plan = SpeechPlan(config, 0)
    assertEquals(PlanAction.NONE, plan.onTick(9_000, inCall = false, speaking = false))
    assertEquals(PlanAction.NONE, plan.onTick(10_000, inCall = true, speaking = false))
    assertEquals(PlanAction.NONE, plan.onTick(15_999, inCall = true, speaking = false))
    assertEquals(PlanAction.SPEAK, plan.onTick(16_000, inCall = true, speaking = false))
  }

  @Test
  fun repeatsAfterTwelveSecondsOfSilenceUpToFourRounds() {
    val plan = inCallPlan()
    var now = 6_000L
    repeat(4) { round ->
      assertEquals(PlanAction.SPEAK, plan.onTick(now, inCall = true, speaking = false))
      assertEquals(round + 1, plan.rounds)
      assertEquals(PlanAction.NONE, plan.onTick(now + 5_000, inCall = true, speaking = true))
      now += 10_000
      plan.onSpeechFinished(now)
      assertEquals(PlanAction.NONE, plan.onTick(now + 11_999, inCall = true, speaking = false))
      now += 12_000
    }
    assertEquals(PlanAction.NONE, plan.onTick(now + 600_000, inCall = true, speaking = false))
    assertEquals(PlanAction.END, endCall(plan, now + 700_000))
  }

  @Test
  fun stopCancelsRepeatsButKeepsWatchingForTheEndOfTheCall() {
    val plan = inCallPlan()
    plan.stopRepeating()
    assertEquals(PlanAction.NONE, plan.onTick(60_000, inCall = true, speaking = false))
    assertEquals(PlanAction.END, endCall(plan, 61_000))
  }

  @Test
  fun manualReadingPostponesTheNextAutomaticOne() {
    val plan = inCallPlan()
    assertEquals(PlanAction.NONE, plan.onTick(6_000, inCall = true, speaking = true))
    plan.onSpeechFinished(13_000)
    assertEquals(PlanAction.NONE, plan.onTick(24_999, inCall = true, speaking = false))
    assertEquals(PlanAction.SPEAK, plan.onTick(25_000, inCall = true, speaking = false))
  }

  @Test
  fun endsWhileSpeakingWhenTheCallEnds() {
    val plan = inCallPlan()
    plan.onTick(6_000, inCall = true, speaking = false)
    assertEquals(PlanAction.NONE, plan.onTick(7_000, inCall = false, speaking = true))
    assertEquals(PlanAction.END, plan.onTick(7_300, inCall = false, speaking = true))
  }

  @Test
  fun ignoresASingleIdleReading() {
    val plan = inCallPlan()
    assertEquals(PlanAction.NONE, plan.onTick(1_000, inCall = false, speaking = false))
    assertEquals(PlanAction.NONE, plan.onTick(1_300, inCall = true, speaking = false))
    assertEquals(PlanAction.NONE, plan.onTick(1_600, inCall = false, speaking = false))
  }

  @Test
  fun givesUpWhenNoCallStarts() {
    val plan = SpeechPlan(config, 0)
    assertEquals(PlanAction.NONE, plan.onTick(299_999, inCall = false, speaking = false))
    assertEquals(PlanAction.NONE, plan.onTick(300_000, inCall = false, speaking = true))
    assertEquals(PlanAction.END, plan.onTick(300_300, inCall = false, speaking = false))
  }

  @Test
  fun retriesARoundThatFailedToStart() {
    val plan = inCallPlan()
    assertEquals(PlanAction.SPEAK, plan.onTick(6_000, inCall = true, speaking = false))
    plan.onRoundFailed(6_000)
    assertEquals(0, plan.rounds)
    assertEquals(PlanAction.NONE, plan.onTick(7_999, inCall = true, speaking = false))
    assertEquals(PlanAction.SPEAK, plan.onTick(8_000, inCall = true, speaking = false))
    assertTrue(plan.callDetected)
  }

  private fun endCall(plan: SpeechPlan, now: Long): PlanAction {
    plan.onTick(now, inCall = false, speaking = false)
    return plan.onTick(now + config.pollMs, inCall = false, speaking = false)
  }
}
