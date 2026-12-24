package com.example.core.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Hashes and verifies the optional 6-12 digit screen lock PIN using PBKDF2WithHmacSHA256
 * with a random per-user 16-byte salt. Never stores plaintext PIN digits.
 */
object PinHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 10_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    data class HashedPin(val hashBase64: String, val saltBase64: String)

    fun isValidPinFormat(pin: String): Boolean {
        return pin.length in 6..12 && pin.all { it.isDigit() }
    }

    fun hashPin(pin: String): HashedPin {
        require(isValidPinFormat(pin)) { "PIN must be 6 to 12 digits." }
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val derived = deriveKey(pin, salt)
        return HashedPin(
            hashBase64 = Base64.encodeToString(derived, Base64.NO_WRAP),
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        )
    }

    fun verifyPin(pin: String, storedHashBase64: String, storedSaltBase64: String): Boolean {
        if (!isValidPinFormat(pin) || storedHashBase64.isBlank() || storedSaltBase64.isBlank()) {
            return false
        }
        return try {
            val salt = Base64.decode(storedSaltBase64, Base64.NO_WRAP)
            val expectedHash = Base64.decode(storedHashBase64, Base64.NO_WRAP)
            val candidateHash = deriveKey(pin, salt)
            MessageDigest.isEqual(expectedHash, candidateHash)
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun deriveKey(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
