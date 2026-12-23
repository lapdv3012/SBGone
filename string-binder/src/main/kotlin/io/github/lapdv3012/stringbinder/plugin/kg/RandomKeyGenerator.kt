package io.github.lapdv3012.stringbinder.plugin.kg

import io.github.lapdv3012.stringbinder.IKeyGenerator
import java.security.SecureRandom

class RandomKeyGenerator @JvmOverloads constructor(
    private val length: Int = DEFAULT_LENGTH
) : IKeyGenerator {

    private val secureRandom = SecureRandom()

    override fun generate(text: String): ByteArray {
        val key = ByteArray(length)
        secureRandom.nextBytes(key)
        return key
    }

    companion object {
        private const val DEFAULT_LENGTH = 8
    }
}
