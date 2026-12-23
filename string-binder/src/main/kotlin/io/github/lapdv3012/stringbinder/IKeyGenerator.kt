package io.github.lapdv3012.stringbinder

import java.io.Serializable

interface IKeyGenerator : Serializable {
    fun generate(text: String): ByteArray
}
