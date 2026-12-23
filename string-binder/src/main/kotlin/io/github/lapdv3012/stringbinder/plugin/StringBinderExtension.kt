package io.github.lapdv3012.stringbinder.plugin

import io.github.lapdv3012.stringbinder.IKeyGenerator
import io.github.lapdv3012.stringbinder.plugin.kg.RandomKeyGenerator

abstract class StringBinderExtension {

    companion object {
        val base64 = StringBinderMode.base64
        val bytes = StringBinderMode.bytes
    }

    /**
     * The package name of the application or the library.
     */
    var packageName: String? = null

    /**
     * The algorithm implementation for String encryption and decryption.
     * Default is the built-in RC4 stream cipher (more secure than XOR).
     *
     * Available built-in implementations:
     * - io.github.lapdv3012.stringbinder.rc4.StringBinderImpl (default, recommended)
     * - io.github.lapdv3012.stringbinder.aes.StringBinderImpl (AES-128)
     * - io.github.lapdv3012.stringbinder.base64xor.StringBinderImpl (Base64+XOR+Rotation)
     * - io.github.lapdv3012.stringbinder.xor.StringBinderImpl (simple XOR, less secure)
     */
    var implementation: String = "io.github.lapdv3012.stringbinder.rc4.StringBinderImpl"

    /**
     * A generator to generate a security key for the encryption and decryption.
     *
     * StringBinder use a 8 length random key generator default.
     */
    var kg : IKeyGenerator  = RandomKeyGenerator()

    /**
     * How the encrypted string presents in java class, default is bytes.
     */
    var mode: StringBinderMode = bytes

    /**
     * Enable or disable the StringBinder plugin. Default is enabled.
     */
    var enable: Boolean = true

    /**
     * Enable or disable the StringBinder debug message print. Default is disabled.
     */
    var debug: Boolean = false

    /**
     * Enable or disable verbose logging during transformation. Default is disabled.
     * This will print detailed logs about which classes are being processed or ignored.
     */
    var debugLog: Boolean = false

    /**
     * The java packages will be applied. Default is effect on all packages.
     */
    var binderPackages : Array<String> = emptyArray()

    /**
     * Packages to exclude from string encryption (whitelist).
     * Default includes: kotlin, kotlinx, java, javax, sun, org.jetbrains
     *
     * Example:
     * excludePackages = ["com.example.library", "com.thirdparty"]
     */
    var excludePackages : Array<String> = emptyArray()

}