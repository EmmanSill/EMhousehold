package com.example.familyos.domain

import java.security.SecureRandom
import java.util.Locale

/**
 * Generates and validates human-friendly, collision-resistant unique family codes
 * (e.g., "FAM-8K4P2W") using an unambiguous 32-character alphabet (omitting 0, O, 1, I).
 */
object FamilyCodeGenerator {

  private const val CODE_PREFIX = "FAM-"
  private const val SUFFIX_LENGTH = 6
  private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
  private val CODE_REGEX = Regex("^[A-Z0-9\\-]{4,20}$")
  private val secureRandom = SecureRandom()

  /**
   * Produces a cryptographically random unique family code in the format "FAM-XXXXXX".
   */
  fun generateUniqueCode(): String {
    val suffix = buildString(SUFFIX_LENGTH) {
      repeat(SUFFIX_LENGTH) {
        append(ALPHABET[secureRandom.nextInt(ALPHABET.length)])
      }
    }
    return "$CODE_PREFIX$suffix"
  }

  /**
   * Normalizes user-entered family codes:
   * - Trims whitespace and converts to uppercase
   * - Strips spaces and converts underscores to hyphens
   * - Converts bare 9-character "FAMXXXXXX" into "FAM-XXXXXX"
   * - Preserves legacy or custom valid codes (4..20 uppercase alphanumeric/hyphen chars)
   */
  fun normalizeCode(raw: String): String {
    val cleaned = raw
      .trim()
      .uppercase(Locale.US)
      .replace(" ", "")
      .replace("_", "-")

    if (cleaned.length == 9 && cleaned.startsWith("FAM") && !cleaned.contains("-")) {
      return "FAM-${cleaned.substring(3)}"
    }
    return cleaned
  }

  /**
   * Matches the Firestore security rules regex `^[A-Z0-9\-]{4,20}$` 1:1.
   */
  fun isValidCodeFormat(raw: String): Boolean {
    val normalized = normalizeCode(raw)
    return CODE_REGEX.matches(normalized)
  }
}
