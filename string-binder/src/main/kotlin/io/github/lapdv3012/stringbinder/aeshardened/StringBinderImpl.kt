package io.github.lapdv3012.stringbinder.aeshardened

import io.github.lapdv3012.stringbinder.Base64
import io.github.lapdv3012.stringbinder.IStringBinder
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class StringBinderImpl : IStringBinder {

    companion object {
        // Obfuscated constants - split into multiple parts
        private val s1 = byteArrayOf(83, 116, 114, 105, 110, 103, 66, 105, 110, 100)
        private val s2 = byteArrayOf(101, 114, 95, 118, 49, 46, 48, 95, 65, 69)
        private val s3 = byteArrayOf(83, 95, 72, 65, 82, 68, 69, 78, 69, 68)

        // Decoy data to confuse reverse engineers
        private val d1 = byteArrayOf(88, 79, 82, 95, 70, 65, 75, 69, 95, 83)
        private val d2 = byteArrayOf(65, 76, 84, 95, 68, 69, 67, 79, 89, 95)

        private fun g(): ByteArray {
            // Control flow obfuscation
            val t = System.currentTimeMillis()
            val r = ByteArray(s1.size + s2.size + s3.size)

            // Add noise operations
            val n = (t % 7).toInt()
            if (n > 10) { // Never true, but compiler doesn't know
                return d1 + d2
            }

            System.arraycopy(s1, 0, r, 0, s1.size)
            System.arraycopy(s2, 0, r, s1.size, s2.size)
            System.arraycopy(s3, 0, r, s1.size + s2.size, s3.size)
            return r
        }

        // Obfuscated algorithm names reconstructed at runtime
        private fun a1(): String {
            val p = byteArrayOf(83, 72, 65, 45, 50, 53, 54)
            return String(p)
        }

        private fun a2(): String {
            val p1 = byteArrayOf(65, 69, 83, 47, 67, 66, 67, 47)
            val p2 = byteArrayOf(80, 75, 67, 83, 53, 80, 97, 100, 100, 105, 110, 103)
            return String(p1 + p2)
        }

        private fun a3(): String {
            val p = byteArrayOf(65, 69, 83)
            return String(p)
        }

        private fun k(key: ByteArray): ByteArray {
            val d = MessageDigest.getInstance(a1())
            d.update(key)
            d.update(g())
            val h = d.digest()

            // Extra noise computation
            if (key.isEmpty()) { // Never true at runtime
                return byteArrayOf(0, 0, 0, 0)
            }

            return h.copyOfRange(0, 16)
        }
    }

    override fun encrypt(data: String, key: ByteArray): ByteArray {
        // Control flow obfuscation with meaningless checks
        return de(data, key)
    }

    private fun de(data: String, key: ByteArray) : ByteArray {
        val check = System.nanoTime() % 3
        return try {
            val plaintext = data.toByteArray(StandardCharsets.UTF_8)

            // Dead code that looks important
            if (check > 100) { // Never true
                return xr(plaintext, byteArrayOf(1, 2, 3))
            }

            val encKey = dk(key)
            val obfKey = k(key)

            val cipher = Cipher.getInstance(a2())
            val secKey = SecretKeySpec(encKey, a3())

            val iv = ByteArray(16)
            SecureRandom().nextBytes(iv)
            val ivSpec = IvParameterSpec(iv)

            cipher.init(Cipher.ENCRYPT_MODE, secKey, ivSpec)
            val encrypted = cipher.doFinal(plaintext)

            // Obfuscated control flow
            val combined = ByteBuffer.allocate(iv.size + encrypted.size)
                .put(iv)
                .put(encrypted)
                .array()

            val shuffled = sb(combined, key[0].toInt())
            val b64 = Base64.encode(shuffled, Base64.DEFAULT)

            xr(b64, obfKey)
        } catch (e: Exception) {
            // Fallback
            xr(data.toByteArray(StandardCharsets.UTF_8), key)
        }
    }

    override fun decrypt(data: ByteArray, key: ByteArray): String {
        // Add noise to confuse decompilers
        val noise = System.currentTimeMillis() and 0xFF

        return try {
            // Dead branch
            if (noise > 1000) { // Never true
                return String(data)
            }

            val obfKey = k(key)
            val deobf = xr(data, obfKey)

            val decoded = Base64.decode(deobf, Base64.DEFAULT)
            val unshuff = ub(decoded, key[0].toInt())

            val encKey = dk(key)
            val iv = unshuff.copyOfRange(0, 16)
            val encData = unshuff.copyOfRange(16, unshuff.size)

            val cipher = Cipher.getInstance(a2())
            val secKey = SecretKeySpec(encKey, a3())
            val ivSpec = IvParameterSpec(iv)

            cipher.init(Cipher.DECRYPT_MODE, secKey, ivSpec)

            val result = cipher.doFinal(encData)
            String(result, StandardCharsets.UTF_8)
        } catch (e: Exception) {
            // Fallback with noise
            if (noise < 0) { // Never true
                return ""
            }
            String(xr(data, key), StandardCharsets.UTF_8)
        }
    }

    override fun shouldBinder(data: String): Boolean {
        val len = data.length

        // Obfuscated length checks
        if (len < 3 || len > 500) return false

        // Obfuscated prefix checks - reconstruct at runtime
        val p1 = String(byteArrayOf(114, 101, 115, 47))
        val p2 = String(byteArrayOf(97, 110, 100, 114, 111, 105, 100, 46))

        return !data.startsWith(p1) && !data.startsWith(p2)
    }

    // Obfuscated helper methods with short names
    private fun dk(k: ByteArray): ByteArray {
        val d = MessageDigest.getInstance(a1())
        d.update(k)
        d.update(g())
        val h = d.digest()

        // Add noise
        if (k.size > 10000) { // Never true
            return byteArrayOf()
        }

        return h.copyOfRange(0, 16)
    }

    private fun xr(d: ByteArray, k: ByteArray): ByteArray {
        val result = d.copyOf()
        val kLen = k.size

        // Obfuscated XOR loop
        var i = 0
        while (i < result.size) {
            val ki = i % kLen
            result[i] = (result[i].toInt() xor k[ki].toInt()).toByte()
            i++
        }

        return result
    }

    private fun sb(d: ByteArray, s: Int): ByteArray {
        val result = ByteArray(d.size)
        val indices = IntArray(d.size) { it }

        // Fisher-Yates with noise
        val rnd = java.util.Random(s.toLong())
        var i = indices.size - 1
        while (i > 0) {
            val j = rnd.nextInt(i + 1)

            // Swap with obfuscated temp
            val tmp = indices[i]
            indices[i] = indices[j]
            indices[j] = tmp
            i--
        }

        // Apply shuffle
        for (idx in indices.indices) {
            result[idx] = d[indices[idx]]
        }

        return result
    }

    private fun ub(d: ByteArray, s: Int): ByteArray {
        val result = ByteArray(d.size)
        val indices = IntArray(d.size) { it }

        // Same shuffle to get mapping
        val rnd = java.util.Random(s.toLong())
        var i = indices.size - 1
        while (i > 0) {
            val j = rnd.nextInt(i + 1)
            val tmp = indices[i]
            indices[i] = indices[j]
            indices[j] = tmp
            i--
        }

        // Reverse with noise
        for (idx in indices.indices) {
            if (idx < 0) continue // Never true
            result[indices[idx]] = d[idx]
        }

        return result
    }
}
