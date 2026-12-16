/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.core

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * The passcode that opens the app when it is disguised. Only a salted, slow hash is stored, so the
 * passcode cannot be read back from the phone's storage.
 */
object Passcode {
    private const val ITERATIONS = 20_000
    private const val ALGORITHM = "PBKDF2WithHmacSHA1" // available on every Android version

    /** "iterations:salt:hash", all hex. */
    fun hash(passcode: String, salt: ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }, iterations: Int = ITERATIONS): String {
        val key = derive(normalize(passcode), salt, iterations)
        return "$iterations:${salt.hex()}:${key.hex()}"
    }

    fun verify(passcode: String, stored: String?): Boolean {
        val parts = stored?.split(":") ?: return false
        if (parts.size != 3) return false
        val iterations = parts[0].toIntOrNull() ?: return false
        val salt = parts[1].unhex() ?: return false
        val expected = parts[2].unhex() ?: return false
        return MessageDigest.isEqual(derive(normalize(passcode), salt, iterations), expected)
    }

    /** Spaces at the ends and letter case do not matter: "Ave Maria" = "ave maria ". */
    fun normalize(passcode: String) = passcode.trim().lowercase()

    /** At least 4 characters; a calculator code must be digits only. */
    fun isAcceptable(passcode: String, digitsOnly: Boolean): Boolean {
        val p = normalize(passcode)
        return p.length in 4..64 && (!digitsOnly || p.all { it.isDigit() })
    }

    private fun derive(passcode: String, salt: ByteArray, iterations: Int): ByteArray =
        SecretKeyFactory.getInstance(ALGORITHM).generateSecret(PBEKeySpec(passcode.toCharArray(), salt, iterations, 256)).encoded

    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
    private fun String.unhex(): ByteArray? =
        if (length % 2 != 0) null else runCatching { ByteArray(length / 2) { substring(it * 2, it * 2 + 2).toInt(16).toByte() } }.getOrNull()
}
