package io.github.lapdv3012.stringbinder.xor

import io.github.lapdv3012.stringbinder.IStringBinder
import java.nio.charset.StandardCharsets

class StringBinderImpl : IStringBinder {

    override fun encrypt(data: String, key: ByteArray): ByteArray {
        return xor(data.toByteArray(StandardCharsets.UTF_8).copyOf(), key)
    }

    override fun decrypt(data: ByteArray, key: ByteArray): String {
        return String(xor(data.copyOf(), key), StandardCharsets.UTF_8)
    }

    override fun shouldBinder(data: String): Boolean {
        return true
    }

    private fun xor(data: ByteArray, key: ByteArray): ByteArray {
        val len = data.size
        val lenKey = key.size
        var i = 0
        var j = 0
        while (i < len) {
            if (j >= lenKey) {
                j = 0
            }
            data[i] = (data[i].toInt() xor key[j].toInt()).toByte()
            i++
            j++
        }
        return data
    }
}
