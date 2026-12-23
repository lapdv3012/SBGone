package io.github.lapdv3012.stringbinder

interface IStringBinder {
    fun encrypt(data: String, key: ByteArray): ByteArray
    fun decrypt(data: ByteArray, key: ByteArray): String
    fun shouldBinder(data: String): Boolean
}
