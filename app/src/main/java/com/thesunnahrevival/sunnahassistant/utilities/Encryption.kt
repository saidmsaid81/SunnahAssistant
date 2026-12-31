package com.thesunnahrevival.sunnahassistant.utilities

import java.nio.ByteBuffer
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class Encryption {

    /**
     * Encrypts [dataToEncrypt] using AES-256-GCM with a PBKDF2-derived key and returns a
     * versioned binary blob:
     * `[MAGIC:4 ("SABK")][VERSION:1][KDF_ID:1][ITERATIONS:4][SALT:32][IV:12][CIPHERTEXT+TAG]`
     * The header is bound as GCM AAD so tampering with KDF parameters is rejected.
     */
    fun encrypt(dataToEncrypt: ByteArray, password: String): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(SALT_LENGTH).also(random::nextBytes)
        val iv = ByteArray(GCM_IV_LENGTH).also(random::nextBytes)
        val (kdfId, iterations, keyBytes) = deriveKey(password, salt)
        return try {
            val header = ByteBuffer.allocate(HEADER_LENGTH)
                .put(MAGIC)
                .put(FORMAT_VERSION)
                .put(kdfId)
                .putInt(iterations)
                .put(salt)
                .put(iv)
                .array()

            val cipher = Cipher.getInstance(GCM_TRANSFORMATION)
            cipher.init(
                Cipher.ENCRYPT_MODE,
                SecretKeySpec(keyBytes, "AES"),
                GCMParameterSpec(GCM_TAG_BITS, iv)
            )
            cipher.updateAAD(header)
            val ciphertext = cipher.doFinal(dataToEncrypt)

            ByteArray(header.size + ciphertext.size).also { output ->
                header.copyInto(output, destinationOffset = 0)
                ciphertext.copyInto(output, destinationOffset = header.size)
            }
        } finally {
            keyBytes.fill(0)
        }
    }

    /** Returns true if [data] starts with the v1 binary encrypted backup header. */
    fun isVersionedFormat(data: ByteArray): Boolean =
        data.size > HEADER_LENGTH &&
            MAGIC.indices.all { data[it] == MAGIC[it] }

    /**
     * Decrypts a versioned AES-256-GCM binary backup produced by [encrypt].
     * Returns null if the header is malformed or unsupported.
     * Throws [javax.crypto.AEADBadTagException] (a [javax.crypto.BadPaddingException]) on wrong password.
     */
    fun decrypt(data: ByteArray, password: String): ByteArray? {
        if (!isVersionedFormat(data)) return null
        val buffer = ByteBuffer.wrap(data)
        val magic = ByteArray(MAGIC.size).also(buffer::get)
        if (!magic.contentEquals(MAGIC)) return null

        val version = buffer.get()
        if (version != FORMAT_VERSION) return null

        val kdfId = buffer.get()
        val algorithm = when (kdfId) {
            KDF_PBKDF2_SHA256 -> ALGORITHM_PBKDF2_SHA256
            KDF_PBKDF2_SHA1 -> ALGORITHM_PBKDF2_SHA1
            else -> return null
        }
        val iterations = buffer.int
        if (iterations !in MIN_ITERATIONS..MAX_ITERATIONS) return null

        val salt = ByteArray(SALT_LENGTH).also(buffer::get)
        val iv = ByteArray(GCM_IV_LENGTH).also(buffer::get)
        val ciphertext = ByteArray(buffer.remaining()).also(buffer::get)
        if (ciphertext.size <= GCM_TAG_BITS / 8) return null

        val header = data.copyOfRange(0, HEADER_LENGTH)
        val keyBytes = deriveKeyBytes(password, salt, algorithm, iterations)
        return try {
            val cipher = Cipher.getInstance(GCM_TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(keyBytes, "AES"),
                GCMParameterSpec(GCM_TAG_BITS, iv)
            )
            cipher.updateAAD(header)
            cipher.doFinal(ciphertext)
        } finally {
            keyBytes.fill(0)
        }
    }

    /** Read-only fallback for legacy v2.x AES/CBC backups serialized as a Map. */
    fun decryptLegacy(map: Map<String, ByteArray>, password: String): ByteArray? {
        val salt = map["salt"] ?: return null
        val initializationVector = map["iv"] ?: return null
        val encrypted = map["encrypted"] ?: return null

        val keyBytes = deriveKeyBytes(password, salt, ALGORITHM_PBKDF2_SHA1, LEGACY_ITERATIONS)
        return try {
            val cipher = Cipher.getInstance(LEGACY_TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(keyBytes, "AES"),
                IvParameterSpec(initializationVector)
            )
            cipher.doFinal(encrypted)
        } finally {
            keyBytes.fill(0)
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): Triple<Byte, Int, ByteArray> =
        try {
            Triple(
                KDF_PBKDF2_SHA256,
                PBKDF2_SHA256_ITERATIONS,
                deriveKeyBytes(password, salt, ALGORITHM_PBKDF2_SHA256, PBKDF2_SHA256_ITERATIONS)
            )
        } catch (_: NoSuchAlgorithmException) {
            // Android 7.0–7.1 (API 24–25) lacks PBKDF2WithHmacSHA256.
            Triple(
                KDF_PBKDF2_SHA1,
                PBKDF2_SHA1_ITERATIONS,
                deriveKeyBytes(password, salt, ALGORITHM_PBKDF2_SHA1, PBKDF2_SHA1_ITERATIONS)
            )
        }

    private fun deriveKeyBytes(
        password: String,
        salt: ByteArray,
        algorithm: String,
        iterations: Int
    ): ByteArray {
        val chars = password.toCharArray()
        val keySpec = PBEKeySpec(chars, salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(algorithm).generateSecret(keySpec).encoded
        } finally {
            keySpec.clearPassword()
            chars.fill('\u0000')
        }
    }

    private companion object {
        val MAGIC = byteArrayOf('S'.code.toByte(), 'A'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte())
        const val FORMAT_VERSION: Byte = 1
        const val KDF_PBKDF2_SHA256: Byte = 1
        const val KDF_PBKDF2_SHA1: Byte = 2

        const val ALGORITHM_PBKDF2_SHA256 = "PBKDF2WithHmacSHA256"
        const val ALGORITHM_PBKDF2_SHA1 = "PBKDF2WithHmacSHA1"
        const val GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        const val LEGACY_TRANSFORMATION = "AES/CBC/PKCS7Padding"

        const val KEY_BITS = 256
        const val GCM_TAG_BITS = 128
        const val SALT_LENGTH = 32
        const val GCM_IV_LENGTH = 12
        const val HEADER_LENGTH = 4 + 1 + 1 + 4 + SALT_LENGTH + GCM_IV_LENGTH

        const val PBKDF2_SHA256_ITERATIONS = 600_000
        const val PBKDF2_SHA1_ITERATIONS = 600_000
        const val LEGACY_ITERATIONS = 1324
        const val MIN_ITERATIONS = 10_000
        const val MAX_ITERATIONS = 2_000_000
    }
}