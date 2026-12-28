package expo.modules.callspeaker

class BlockedNumberException : IllegalArgumentException("Practice number required")

object PhoneGuard {
  private val blocked = setOf("911", "112", "999", "000", "113", "114", "115")
  private val allowedInput = Regex("^\\+?[0-9 ().-]+$")
  private val emergencyPrefix = Regex("^1?911.*")

  fun requireSafe(input: String, isEmergency: (String) -> Boolean): String {
    val trimmed = input.trim()
    val digits = trimmed.filter { it in '0'..'9' }
    if (
      !allowedInput.matches(trimmed) ||
      digits.length !in 7..15 ||
      digits in blocked ||
      emergencyPrefix.matches(digits)
    ) {
      throw BlockedNumberException()
    }
    val number = if (trimmed.startsWith("+")) "+$digits" else digits
    if (isEmergency(number) || isEmergency(digits)) throw BlockedNumberException()
    return number
  }
}
