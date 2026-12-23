package io.github.lapdv3012.stringbinder.plugin.utils

object TextUtils {
    fun isEmpty(str: CharSequence?): Boolean {
        return str == null || str.isEmpty()
    }

    fun isEmptyAfterTrim(str: String?): Boolean {
        return str == null || str.isEmpty() || str.trim().isEmpty()
    }
}
