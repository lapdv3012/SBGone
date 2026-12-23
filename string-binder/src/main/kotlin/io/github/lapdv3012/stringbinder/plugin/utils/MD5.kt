package io.github.lapdv3012.stringbinder.plugin.utils

import java.security.MessageDigest

object MD5 {
    fun getMessageDigest(buffer: ByteArray): String? {
        return try {
            val mdTemp = MessageDigest.getInstance("MD5")
            mdTemp.update(buffer)
            val md = mdTemp.digest()
            md.joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
