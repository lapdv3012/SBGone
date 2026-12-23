package io.github.lapdv3012.stringbinder.rc4

import io.github.lapdv3012.stringbinder.IStringBinder
import java.nio.charset.StandardCharsets

/**
 * RC4 stream cipher implementation for StringBinder
 * More secure than XOR, lighter than AES
 */
class StringBinderImpl : IStringBinder {

    override fun encrypt(data: String, key: ByteArray): ByteArray {
        return rc4(data.toByteArray(StandardCharsets.UTF_8), key)
    }

    override fun decrypt(data: ByteArray, key: ByteArray): String {
        return String(rc4(data, key), StandardCharsets.UTF_8)
    }

    override fun shouldBinder(data: String): Boolean {
        // Filter out single characters and digits
        if (data.length == 1) return false
        // Filter out very short strings, very long strings
        if (data.length < 3 || data.length > 500) return false
        // Filter out resource paths
        if (data.startsWith("res/") || data.startsWith("android.")) return false
        return true
    }

    /**
     * RC4 encryption/decryption
     * RC4 is symmetric, so same function for encrypt and decrypt
     */
    private fun rc4(data: ByteArray, key: ByteArray): ByteArray {
        // Initialize S-box
        val s = IntArray(256) { it }

        // Key scheduling algorithm (KSA)
        var j = 0
        for (i in 0 until 256) {
            j = (j + s[i] + key[i % key.size].toInt() and 0xFF) % 256
            // Swap s[i] and s[j]
            val temp = s[i]
            s[i] = s[j]
            s[j] = temp
        }

        // Pseudo-random generation algorithm (PRGA)
        val result = ByteArray(data.size)
        var i = 0
        j = 0
        for (k in data.indices) {
            i = (i + 1) % 256
            j = (j + s[i]) % 256

            // Swap s[i] and s[j]
            val temp = s[i]
            s[i] = s[j]
            s[j] = temp

            // XOR with keystream
            val t = (s[i] + s[j]) % 256
            result[k] = (data[k].toInt() xor s[t]).toByte()
        }

        return result
    }
}
