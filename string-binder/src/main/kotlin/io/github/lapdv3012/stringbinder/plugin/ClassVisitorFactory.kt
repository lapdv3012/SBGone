package io.github.lapdv3012.stringbinder.plugin

import io.github.lapdv3012.stringbinder.IKeyGenerator
import io.github.lapdv3012.stringbinder.IStringBinder
import io.github.lapdv3012.stringbinder.plugin.utils.Log
import io.github.lapdv3012.stringbinder.plugin.utils.TextUtils
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.Opcodes

object ClassVisitorFactory {

    private val excludedClasses = mutableListOf<String>()
    private val encryptedClasses = mutableListOf<String>()

    fun create(
        stringBinderImpl: IStringBinder,
        logs: MutableList<String>,
        binderPackages: Array<String>?,
        kg: IKeyGenerator,
        binderClassName: String,
        className: String,
        mode: StringBinderMode,
        cv: ClassVisitor,
        excludePackages: Array<String>
    ): ClassVisitor {
        // Set custom exclude packages to WhiteLists
        WhiteLists.setExcludePackages(excludePackages)

        val isWhitelisted = WhiteLists.inWhiteList(className)
        val isInBinder = isInBinderPackages(binderPackages, className)

        val trueClassName = className.replace('/', '.')

        if (isWhitelisted || !isInBinder) {
            val reason = when {
                isWhitelisted -> "whitelisted/excluded"
                !isInBinder -> "not in binder packages"
                else -> "unknown"
            }
            excludedClasses.add("$trueClassName ($reason)")
            Log.v("StringBinder ignore: $trueClassName ($reason)")
            return createEmpty(cv)
        }
        encryptedClasses.add(trueClassName)
        Log.v("StringBinder execute: $trueClassName")
        return StringBinderClassVisitor(stringBinderImpl, logs, binderClassName, cv, kg, mode)
    }

    fun getExcludedClasses(): List<String> = excludedClasses.toList()
    fun getEncryptedClasses(): List<String> = encryptedClasses.toList()
    fun reset() {
        excludedClasses.clear()
        encryptedClasses.clear()
    }

    private fun createEmpty(cv: ClassVisitor): ClassVisitor {
        return object : ClassVisitor(Opcodes.ASM9, cv) {}
    }

    private fun isInBinderPackages(binderPackages: Array<String>?, className: String): Boolean {
        if (TextUtils.isEmpty(className)) {
            return false
        }
        if (binderPackages == null || binderPackages.isEmpty()) {
            return true
        }
        val trueClassName = className.replace('/', '.')
        return binderPackages.any { trueClassName.startsWith("$it.") }
    }
}
