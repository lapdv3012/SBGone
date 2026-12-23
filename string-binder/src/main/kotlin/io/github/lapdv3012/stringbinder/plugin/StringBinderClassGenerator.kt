package io.github.lapdv3012.stringbinder.plugin

import io.github.lapdv3012.stringbinder.plugin.utils.SetUtils
import com.squareup.javawriter.JavaWriter
import java.io.File
import java.io.FileWriter
import java.io.IOException
import javax.lang.model.element.Modifier

object StringBinderClassGenerator {

    fun generate(
        outputFile: File,
        packageName: String,
        className: String,
        implementation: String,
        mode: StringBinderMode
    ) {
        val outputDir = outputFile.parentFile
        if (!outputDir.exists() && !outputDir.mkdirs()) {
            throw IOException("Can not mkdirs the dir: $outputDir")
        }

        val lastIndexOfDot = implementation.lastIndexOf(".")
        val implementationSimpleClassName = if (lastIndexOfDot == -1) {
            implementation
        } else {
            implementation.substring(implementation.lastIndexOf(".") + 1)
        }

        JavaWriter(FileWriter(outputFile)).use { javaWriter ->
            javaWriter.emitPackage(packageName)
            javaWriter.emitEmptyLine()
            javaWriter.emitImports(implementation)
            javaWriter.emitEmptyLine()
            if (mode == StringBinderMode.base64) {
                javaWriter.emitImports("io.github.lapdv3012.stringbinder.Base64")
            }

            javaWriter.emitJavadoc("Generated code from StringBinder gradle plugin. Do not modify!")
            javaWriter.beginType(
                className, "class", SetUtils.fromArray(
                    Modifier.PUBLIC,
                    Modifier.FINAL
                )
            )

            javaWriter.emitField(
                implementationSimpleClassName, "IMPL",
                SetUtils.fromArray(Modifier.PRIVATE, Modifier.STATIC, Modifier.FINAL),
                "new $implementationSimpleClassName()"
            )

            javaWriter.emitEmptyLine()
            when (mode) {
                StringBinderMode.base64 -> {
                    javaWriter.beginMethod(
                        String::class.java.simpleName, "decrypt",
                        SetUtils.fromArray(Modifier.PUBLIC, Modifier.STATIC),
                        String::class.java.simpleName, "value",
                        String::class.java.simpleName, "key"
                    )
                    javaWriter.emitStatement(
                        "return IMPL.decrypt(Base64.decode(value, Base64.DEFAULT), " +
                                "Base64.decode(key, Base64.DEFAULT))"
                    )
                    javaWriter.endMethod()
                }
                StringBinderMode.bytes -> {
                    javaWriter.beginMethod(
                        String::class.java.simpleName, "decrypt",
                        SetUtils.fromArray(Modifier.PUBLIC, Modifier.STATIC),
                        ByteArray::class.java.simpleName, "value",
                        ByteArray::class.java.simpleName, "key"
                    )
                    javaWriter.emitStatement("return IMPL.decrypt(value, key)")
                    javaWriter.endMethod()
                }
            }

            javaWriter.emitEmptyLine()
            javaWriter.endType()
        }
    }
}
