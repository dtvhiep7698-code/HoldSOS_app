package expo.modules.callspeaker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PhoneGuardTest {
  private val rejected = listOf(
    "911", "9-1-1", " 911 ", "+911", "1911", "+1 911", "1-911", "(911)", "9 1 1",
    "9111234", "911 555 0100", "+1 911 555 0100", "911911911",
    "112", "999", "000", "113", "114", "115", "988", "933", "411",
    "", "   ", "+", "abc", "555123", "555-0100;911", "7145550100,911", "7145550100#",
    "*67 7145550100", "714555010a", "++17145550100", "1234567890123456",
    "\u0669\u0661\u0661", "\uFF19\uFF11\uFF11"
  )

  @Test
  fun rejectsEmergencyAndMalformedNumbers() {
    rejected.forEach { input ->
      assertThrows(input, BlockedNumberException::class.java) {
        PhoneGuard.requireSafe(input) { false }
      }
    }
  }

  @Test
  fun rejectsNumbersTheDeviceReportsAsEmergency() {
    assertThrows(BlockedNumberException::class.java) {
      PhoneGuard.requireSafe("7145550100") { it == "7145550100" }
    }
    assertThrows(BlockedNumberException::class.java) {
      PhoneGuard.requireSafe("+17145550100") { it == "17145550100" }
    }
  }

  @Test
  fun acceptsOrdinaryNumbers() {
    assertEquals("7145550100", PhoneGuard.requireSafe("(714) 555-0100") { false })
    assertEquals("7145550911", PhoneGuard.requireSafe("714 555 0911") { false })
    assertEquals("+84900000000", PhoneGuard.requireSafe("+84 90 000 0000") { false })
  }
}
