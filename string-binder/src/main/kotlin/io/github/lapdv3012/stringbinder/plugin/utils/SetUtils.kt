package io.github.lapdv3012.stringbinder.plugin.utils

object SetUtils {
    fun <T> fromArray(vararg array: T): Set<T> {
        return array.toSet()
    }
}
