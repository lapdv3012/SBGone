package io.github.lapdv3012.stringbinder.plugin

import io.github.lapdv3012.stringbinder.plugin.utils.TextUtils

internal object WhiteLists {

    private val classWhiteList = mutableListOf<String>()
    private val defaultPackageWhiteList = mutableListOf<String>()
    private var customExcludePackages: Array<String> = emptyArray()

    init {
        addWhiteList("BuildConfig")
        addWhiteList("R")
        addWhiteList("R2")
        addWhiteList("StringBinder")

        // Default system packages whitelist - do not transform these
        // These are SDK/library classes, not app code
        addDefaultPackageWhiteList("kotlin")
        addDefaultPackageWhiteList("kotlinx")
        addDefaultPackageWhiteList("java")
        addDefaultPackageWhiteList("javax")
        addDefaultPackageWhiteList("sun")
        addDefaultPackageWhiteList("org.jetbrains")
    }

    /**
     * Set custom exclude packages from user configuration
     */
    fun setExcludePackages(packages: Array<String>) {
        customExcludePackages = packages
        if (packages.isNotEmpty()) {
            io.github.lapdv3012.stringbinder.plugin.utils.Log.v("WhiteLists: Custom exclude packages set: ${packages.joinToString(", ")}")
        }
    }

    fun inWhiteList(name: String?): Boolean {
        if (TextUtils.isEmpty(name) || name == null) {
            return false
        }
        val fullName = trueClassName(name)
        // Check default package whitelist first
        if (checkPackage(fullName, defaultPackageWhiteList)) {
            return true
        }
        // Check custom exclude packages
        if (checkPackage(fullName, customExcludePackages.toList())) {
            return true
        }
        // Then check class name
        return checkClass(shortClassName(name))
    }

    private fun addWhiteList(name: String) {
        classWhiteList.add(name)
    }

    private fun addDefaultPackageWhiteList(packageName: String) {
        defaultPackageWhiteList.add(packageName)
    }

    private fun checkClass(name: String): Boolean {
        return classWhiteList.any { it == name }
    }

    private fun checkPackage(fullClassName: String, packageList: List<String>): Boolean {
        return packageList.any { pattern ->
            // Exact class match
            fullClassName == pattern ||
            // Package prefix match (e.g., "com.example" matches "com.example.MyClass")
            fullClassName.startsWith("$pattern.") ||
            // Inner class match (e.g., "com.example.MyClass" matches "com.example.MyClass$InnerClass")
            fullClassName.startsWith("$pattern$")
        }
    }

    private fun trueClassName(className: String): String {
        return className.replace('/', '.')
    }

    private fun shortClassName(className: String): String {
        val splitArrays = trueClassName(className).split(".")
        return splitArrays.last()
    }
}
