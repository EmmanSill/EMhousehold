package com.example.familyos.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class LocalAccountSummary(
  val id: String,
  val username: String,
  val displayName: String,
  val role: String,
  val isAdmin: Boolean,
  val linkedMemberId: String,
  val createdAtMillis: Long = 0L,
  val lastSignedInMillis: Long = 0L,
  val avatarPhotoUri: String = ""
)

data class SaltedPasswordHash(
  val saltHex: String,
  val hashHex: String
)

object LocalPasswordHasher {
  private const val SALT_BYTES = 16
  private const val ITERATIONS = 100_000
  private const val KEY_LENGTH_BITS = 256
  private const val ALGORITHM = "PBKDF2WithHmacSHA256"
  private val USERNAME_REGEX = Regex("^[a-z0-9._-]{3,32}$")
  private val secureRandom = SecureRandom()

  fun normalizeUsername(raw: String): String =
    raw.trim().lowercase(Locale.US)

  fun validateRegistration(
    displayName: String,
    username: String,
    password: String,
    confirmPassword: String
  ): Result<String> {
    val cleanName = displayName.trim()
    val cleanUser = normalizeUsername(username)
    return when {
      cleanName.isBlank() ->
        Result.failure(IllegalArgumentException("Please enter a display name."))
      cleanName.length > 60 ->
        Result.failure(IllegalArgumentException("Display name must be 60 characters or fewer."))
      !USERNAME_REGEX.matches(cleanUser) ->
        Result.failure(
          IllegalArgumentException(
            "Username must be 3–32 characters using letters, numbers, dots, dashes, or underscores."
          )
        )
      password.length < 6 ->
        Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
      password.length > 128 ->
        Result.failure(IllegalArgumentException("Password must be 128 characters or fewer."))
      password != confirmPassword ->
        Result.failure(IllegalArgumentException("Passwords do not match."))
      else -> Result.success(cleanUser)
    }
  }

  fun validateSignIn(username: String, password: String): Result<String> {
    val cleanUser = normalizeUsername(username)
    return when {
      cleanUser.isBlank() ->
        Result.failure(IllegalArgumentException("Please enter your username."))
      password.isEmpty() ->
        Result.failure(IllegalArgumentException("Please enter your password."))
      else -> Result.success(cleanUser)
    }
  }

  fun createSaltedHash(password: String): SaltedPasswordHash {
    val salt = ByteArray(SALT_BYTES)
    secureRandom.nextBytes(salt)
    val hash = pbkdf2(password.toCharArray(), salt)
    return SaltedPasswordHash(
      saltHex = salt.toHex(),
      hashHex = hash.toHex()
    )
  }

  fun verifyPassword(
    password: String,
    saltHex: String,
    expectedHashHex: String
  ): Boolean {
    if (saltHex.isBlank() || expectedHashHex.isBlank()) return false
    val salt = saltHex.fromHexOrNull() ?: return false
    val expected = expectedHashHex.fromHexOrNull() ?: return false
    val computed = pbkdf2(password.toCharArray(), salt)
    return MessageDigest.isEqual(computed, expected)
  }

  private fun pbkdf2(passwordChars: CharArray, salt: ByteArray): ByteArray {
    val spec = PBEKeySpec(passwordChars, salt, ITERATIONS, KEY_LENGTH_BITS)
    return try {
      SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
    } finally {
      spec.clearPassword()
      passwordChars.fill('\u0000')
    }
  }

  private fun ByteArray.toHex(): String =
    joinToString(separator = "") { byte -> "%02x".format(byte) }

  private fun String.fromHexOrNull(): ByteArray? {
    if (length % 2 != 0) return null
    val out = ByteArray(length / 2)
    for (i in indices step 2) {
      val hi = this[i].digitToIntOrNull(16) ?: return null
      val lo = this[i + 1].digitToIntOrNull(16) ?: return null
      out[i / 2] = ((hi shl 4) or lo).toByte()
    }
    return out
  }
}
