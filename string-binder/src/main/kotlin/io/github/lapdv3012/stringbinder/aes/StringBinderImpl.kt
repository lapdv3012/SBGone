package io.github.lapdv3012.stringbinder.aes

import io.github.lapdv3012.stringbinder.IStringBinder
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * AES-CBC encryption implementation for StringBinder
 * More secure than ECB mode - uses random IV for each encryption
 */
class StringBinderImpl : IStringBinder {

    override fun encrypt(data: String, key: ByteArray): ByteArray {
        return try {
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            val secretKey = SecretKeySpec(hashKey(key), "AES")

            // Generate random IV
            val iv = ByteArray(16)
            SecureRandom().nextBytes(iv)
            val ivSpec = IvParameterSpec(iv)

            cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivSpec)
            val encrypted = cipher.doFinal(data.toByteArray(StandardCharsets.UTF_8))

            // Prepend IV to encrypted data: [IV][Encrypted Data]
            ByteBuffer.allocate(iv.size + encrypted.size)
                .put(iv)
                .put(encrypted)
                .array()
        } catch (e: Exception) {
            // Fallback to XOR if AES fails
            xor(data.toByteArray(StandardCharsets.UTF_8), key)
        }
    }

    override fun decrypt(data: ByteArray, key: ByteArray): String {
        return try {
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            val secretKey = SecretKeySpec(hashKey(key), "AES")

            // Extract IV from first 16 bytes
            val iv = data.copyOfRange(0, 16)
            val ivSpec = IvParameterSpec(iv)

            // Extract encrypted data
            val encryptedData = data.copyOfRange(16, data.size)

            cipher.init(Cipher.DECRYPT_MODE, secretKey, ivSpec)
            String(cipher.doFinal(encryptedData), StandardCharsets.UTF_8)
        } catch (e: Exception) {
            // Fallback to XOR if AES fails
            String(xor(data, key), StandardCharsets.UTF_8)
        }
    }

    override fun shouldBinder(data: String): Boolean {
        // Filter out very short strings and very long strings
        return data.length in 3..500
    }

    /**
     * Hash key to 128-bit (16 bytes) for AES
     */
    private fun hashKey(key: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("MD5")
        return digest.digest(key)
    }

    /**
     * XOR fallback for compatibility
     */
    private fun xor(data: ByteArray, key: ByteArray): ByteArray {
        val result = data.copyOf()
        val keyLen = key.size
        for (i in result.indices) {
            result[i] = (result[i].toInt() xor key[i % keyLen].toInt()).toByte()
        }
        return result
    }
}
