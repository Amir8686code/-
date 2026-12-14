package com.example.data.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic password hashing (PBKDF2-HMAC-SHA256) and strict input validation.
 * Passwords are never stored or logged in plaintext.
 */
object PasswordHasher {
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    fun hashPassword(password: String): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val derived = pbkdf2(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        return "pbkdf2_sha256\$$ITERATIONS\$$saltB64\$$hashB64"
    }

    fun verifyPassword(password: String, storedHash: String): Boolean {
        val parts = storedHash.split("$")
        if (parts.size != 4 || parts[0] != "pbkdf2_sha256") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = try { Base64.decode(parts[2], Base64.NO_WRAP) } catch (_: Exception) { return false }
        val expected = try { Base64.decode(parts[3], Base64.NO_WRAP) } catch (_: Exception) { return false }
        val actual = pbkdf2(password.toCharArray(), salt, iterations, expected.size * 8)
        return MessageDigest.isEqual(expected, actual)
    }

    private fun pbkdf2(chars: CharArray, salt: ByteArray, iterations: Int, keyBits: Int): ByteArray {
        val spec = PBEKeySpec(chars, salt, iterations, keyBits)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    /** Normalizes Persian/Arabic digits to ASCII and checks valid 11-digit Iranian mobile (09XXXXXXXXX). */
    fun normalizePersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input.trim()) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun isValidIranianMobile(phone: String): Boolean {
        val normalized = normalizePersianDigits(phone)
        return normalized.matches(Regex("^09\\d{9}$"))
    }

    fun isValidHttpsUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        val hostPart = trimmed.removePrefix("https://").substringBefore("/").substringBefore(":")
        if (hostPart.isBlank() || !hostPart.contains(".")) return false
        // Disallow loopback/private ranges for external server config
        if (hostPart == "localhost" || hostPart.startsWith("127.") ||
            hostPart.startsWith("10.") || hostPart.startsWith("192.168.") ||
            hostPart.startsWith("169.254.")
        ) {
            return false
        }
        return true
    }
}
