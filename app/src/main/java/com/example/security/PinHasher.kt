package com.example.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinHasher {

    private const val SALT_BYTES = 16
    private const val ITERATIONS = 12_000
    private const val KEY_LENGTH_BITS = 256

    data class PinDigest(val saltBase64: String, val hashBase64: String)

    fun generateSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hashPin(pin: String, saltBase64: String = generateSalt()): PinDigest {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        val hashBytes = deriveKey(pin.toCharArray(), salt)
        val hashBase64 = Base64.encodeToString(hashBytes, Base64.NO_WRAP)
        return PinDigest(saltBase64 = saltBase64, hashBase64 = hashBase64)
    }

    fun verifyPin(enteredPin: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
        return try {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val expectedBytes = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
            val actualBytes = deriveKey(enteredPin.toCharArray(), salt)
            MessageDigest.isEqual(actualBytes, expectedBytes)
        } catch (_: Exception) {
            false
        }
    }

    private fun deriveKey(pinChars: CharArray, salt: ByteArray): ByteArray {
        return try {
            val spec = PBEKeySpec(pinChars, salt, ITERATIONS, KEY_LENGTH_BITS)
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } catch (_: Exception) {
            // Fallback to iterated SHA-256 if PBKDF2 algorithm unavailable on older environments
            val digest = MessageDigest.getInstance("SHA-256")
            var current = salt + pinChars.concatToString().toByteArray(Charsets.UTF_8)
            repeat(1000) {
                current = digest.digest(current)
            }
            current
        } finally {
            pinChars.fill('\u0000')
        }
    }
}
