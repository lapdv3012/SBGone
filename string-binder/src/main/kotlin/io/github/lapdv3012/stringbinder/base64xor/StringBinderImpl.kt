package io.github.lapdv3012.stringbinder.base64xor

import io.github.lapdv3012.stringbinder.Base64
import io.github.lapdv3012.stringbinder.IStringBinder
import java.nio.charset.StandardCharsets

/**
 * Base64 + XOR + Rotation encryption implementation
 * Better obfuscation than simple XOR
 */
class StringBinderImpl : IStringBinder {

    override fun encrypt(data: String, key: ByteArray): ByteArray {
        // Step 1: Convert to bytes
        val bytes = data.toByteArray(StandardCharsets.UTF_8)

        // Step 2: XOR encryption
        val xored = xor(bytes, key)

        // Step 3: Rotate bytes (add confusion)
        val rotated = rotate(xored, key[0].toInt())

        // Step 4: Base64 encode
        val base64 = Base64.encode(rotated, Base64.DEFAULT)

        return base64
    }

    override fun decrypt(data: ByteArray, key: ByteArray): String {
        // Step 1: Base64 decode
        val decoded = Base64.decode(data, Base64.DEFAULT)

        // Step 2: Un-rotate bytes
        val unrotated = unrotate(decoded, key[0].toInt())

        // Step 3: XOR decryption
        val xored = xor(unrotated, key)

        return String(xored, StandardCharsets.UTF_8)
    }

    override fun shouldBinder(data: String): Boolean {
        // Filter out very short strings, very long strings, and resource identifiers
        if (data.length < 3 || data.length > 500) return false
        if (data.startsWith("res/") || data.startsWith("android.")) return false
        return true
    }

    /**
     * XOR encryption/decryption
     */
    private fun xor(data: ByteArray, key: ByteArray): ByteArray {
        val result = data.copyOf()
        val keyLen = key.size
        for (i in result.indices) {
            result[i] = (result[i].toInt() xor key[i % keyLen].toInt()).toByte()
        }
        return result
    }

    /**
     * Rotate bytes by offset (add confusion layer)
     */
    private fun rotate(data: ByteArray, offset: Int): ByteArray {
        val result = ByteArray(data.size)
        val normalizedOffset = (offset % data.size + data.size) % data.size
        for (i in data.indices) {
            result[(i + normalizedOffset) % data.size] = data[i]
        }
        return result
    }

    /**
     * Un-rotate bytes
     */
    private fun unrotate(data: ByteArray, offset: Int): ByteArray {
        val result = ByteArray(data.size)
        val normalizedOffset = (offset % data.size + data.size) % data.size
        for (i in data.indices) {
            result[i] = data[(i + normalizedOffset) % data.size]
        }
        return result
    }
}
