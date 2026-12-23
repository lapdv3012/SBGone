package io.github.lapdv3012.stringbinder.plugin.kg

import io.github.lapdv3012.stringbinder.IKeyGenerator
import java.nio.charset.StandardCharsets

class HardCodeKeyGenerator : IKeyGenerator {

    private val key: ByteArray

    constructor(key: String) : this(key.toByteArray(StandardCharsets.UTF_8))

    constructor(key: ByteArray) {
        this.key = key
    }

    override fun generate(text: String): ByteArray {
        return key
    }
}
