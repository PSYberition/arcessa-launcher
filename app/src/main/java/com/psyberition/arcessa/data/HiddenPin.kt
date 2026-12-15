package com.psyberition.arcessa.data

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * The Custom PIN for hidden apps, kept only as a salted PBKDF2WithHmacSHA256 hash. The PIN itself is
 * never stored. A record is `v1$iterations$salt$hash` (salt and hash in base64), so the cost can be
 * raised later without breaking saved PINs.
 */
object PinHash {
    const val MIN_LENGTH = 4
    const val MAX_LENGTH = 16
    const val DEFAULT_ITERATIONS = 210_000
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val SALT_BYTES = 16
    private const val HASH_BITS = 256
    private const val VERSION = "v1"

    /** A PIN is [MIN_LENGTH] to [MAX_LENGTH] digits. */
    fun isValid(pin: String): Boolean = pin.length in MIN_LENGTH..MAX_LENGTH && pin.all { it in '0'..'9' }

    /** Hashes [pin] with a new random salt. Slow by design: call it off the main thread. */
    fun create(pin: String, iterations: Int = DEFAULT_ITERATIONS, random: SecureRandom = SecureRandom()): String {
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val hash = derive(pin, salt, iterations)
        val b64 = Base64.getEncoder()
        return listOf(VERSION, iterations.toString(), b64.encodeToString(salt), b64.encodeToString(hash)).joinToString("$")
    }

    /** True when [pin] matches the [record]. A missing or malformed record never matches. */
    fun verify(pin: String, record: String?): Boolean {
        val parts = record?.split("$") ?: return false
        if (parts.size != 4 || parts[0] != VERSION) return false
        val iterations = parts[1].toIntOrNull()?.takeIf { it in 1..10_000_000 } ?: return false
        return try {
            val salt = Base64.getDecoder().decode(parts[2])
            val expected = Base64.getDecoder().decode(parts[3])
            MessageDigest.isEqual(expected, derive(pin, salt, iterations))
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun derive(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, HASH_BITS)
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
