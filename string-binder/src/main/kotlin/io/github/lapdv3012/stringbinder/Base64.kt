package io.github.lapdv3012.stringbinder

import java.util.Base64 as JavaBase64

object Base64 {
    const val DEFAULT = 0
    const val NO_PADDING = 1
    const val NO_WRAP = 2

    @JvmStatic
    fun decode(str: String, flags: Int): ByteArray {
        return JavaBase64.getDecoder().decode(str)
    }

    @JvmStatic
    fun decode(input: ByteArray, flags: Int): ByteArray {
        return JavaBase64.getDecoder().decode(input)
    }

    @JvmStatic
    fun encode(input: ByteArray, flags: Int): ByteArray {
        val encoder = if (flags and NO_WRAP != 0) {
            JavaBase64.getEncoder().withoutPadding()
        } else {
            JavaBase64.getEncoder()
        }
        return encoder.encode(input)
    }

    @JvmStatic
    fun encodeToString(input: ByteArray, flags: Int): String {
        val encoder = if (flags and NO_WRAP != 0) {
            JavaBase64.getEncoder().withoutPadding()
        } else {
            JavaBase64.getEncoder()
        }
        return encoder.encodeToString(input)
    }
}
