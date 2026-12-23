package io.github.lapdv3012.stringbinder.plugin

import io.github.lapdv3012.stringbinder.Base64
import io.github.lapdv3012.stringbinder.IKeyGenerator
import io.github.lapdv3012.stringbinder.IStringBinder
import io.github.lapdv3012.stringbinder.plugin.utils.TextUtils
import org.objectweb.asm.AnnotationVisitor
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.FieldVisitor
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type

internal class StringBinderClassVisitor(
    private val stringBinderImpl: IStringBinder,
    private val logs: MutableList<String>,
    binderClassName: String,
    cv: ClassVisitor,
    private val keyGenerator: IKeyGenerator,
    mode: StringBinderMode
) : ClassVisitor(Opcodes.ASM9, cv) {

    companion object {
        private const val IGNORE_ANNOTATION = "Lcom/github/megatronking/stringbinder/annotation/StringBinderIgnore;"
    }

    private var isClInitExists = false
    private val staticFinalFields = mutableListOf<ClassStringField>()
    private val staticFields = mutableListOf<ClassStringField>()
    private val finalFields = mutableListOf<ClassStringField>()
    private val fields = mutableListOf<ClassStringField>()
    private var className: String? = null
    private val instructionWriter: InstructionWriter
    private var ignoreClass = false
    private val annotationStrings = mutableSetOf<String>()  // Track strings used in annotations

    init {
        logs.add(binderClassName)
        val binderClassNamePath = binderClassName.replace('.', '/')
        instructionWriter = when (mode) {
            StringBinderMode.base64 -> Base64InstructionWriter(binderClassNamePath)
            StringBinderMode.bytes -> ByteArrayInstructionWriter(binderClassNamePath)
        }
    }

    override fun visit(
        version: Int,
        access: Int,
        name: String,
        signature: String?,
        superName: String?,
        interfaces: Array<String>?
    ) {
        className = name
        super.visit(version, access, name, signature, superName, interfaces)
    }

    override fun visitAnnotation(desc: String, visible: Boolean): AnnotationVisitor? {
        ignoreClass = IGNORE_ANNOTATION == desc
        return super.visitAnnotation(desc, visible)
    }

    override fun visitField(
        access: Int,
        name: String?,
        desc: String,
        signature: String?,
        value: Any?
    ): FieldVisitor? {
        var fieldValue = value
        if (ClassStringField.STRING_DESC == desc && name.isNullOrEmpty().not() && !ignoreClass) {
            // static final, in this condition, the value is null or not null.
            if ((access and Opcodes.ACC_STATIC) != 0 && (access and Opcodes.ACC_FINAL) != 0) {
                staticFinalFields.add(ClassStringField(name, fieldValue as String?))
                fieldValue = null
            }
            // static, in this condition, the value is null.
            if ((access and Opcodes.ACC_STATIC) != 0 && (access and Opcodes.ACC_FINAL) == 0) {
                staticFields.add(ClassStringField(name, fieldValue as String?))
                fieldValue = null
            }

            // final, in this condition, the value is null or not null.
            if ((access and Opcodes.ACC_STATIC) == 0 && (access and Opcodes.ACC_FINAL) != 0) {
                finalFields.add(ClassStringField(name, fieldValue as String?))
                fieldValue = null
            }

            // normal, in this condition, the value is null.
            if ((access and Opcodes.ACC_STATIC) == 0 && (access and Opcodes.ACC_FINAL) == 0) {
                fields.add(ClassStringField(name, fieldValue as String?))
                fieldValue = null
            }
        }
        return super.visitField(access, name, desc, signature, fieldValue)
    }

    override fun visitMethod(
        access: Int,
        name: String,
        desc: String,
        signature: String?,
        exceptions: Array<String>?
    ): MethodVisitor? {
        var mv = super.visitMethod(access, name, desc, signature, exceptions)
        if (mv == null || ignoreClass) {
            return mv
        }

        // Wrap to track annotation strings
        mv = object : MethodVisitor(Opcodes.ASM9, mv) {
            override fun visitAnnotation(descriptor: String, visible: Boolean): AnnotationVisitor? {
                val av = super.visitAnnotation(descriptor, visible)
                return if (av != null) {
                    object : AnnotationVisitor(Opcodes.ASM9, av) {
                        override fun visit(name: String?, value: Any?) {
                            if (value is String) {
                                annotationStrings.add(value)
                            }
                            super.visit(name, value)
                        }
                    }
                } else null
            }
        }

        mv = when (name) {
            "<clinit>" -> {
                isClInitExists = true
                object : MethodVisitor(Opcodes.ASM9, mv) {
                    private var lastStashCst: String? = null

                    override fun visitCode() {
                        super.visitCode()
                        // Here init static final fields.
                        for (field in staticFinalFields) {
                            val fieldValue = field.value
                            if (!canEncrypted(fieldValue) || fieldValue == null) {
                                continue
                            }
                            encryptAndWrite(fieldValue, mv)
                            super.visitFieldInsn(Opcodes.PUTSTATIC, className, field.name, ClassStringField.STRING_DESC)
                        }
                    }

                    override fun visitLdcInsn(cst: Any?) {
                        // Here init static or static final fields, but we must check field name int 'visitFieldInsn'
                        if (cst is String && canEncrypted(cst)) {
                            lastStashCst = cst
                            encryptAndWrite(cst, mv)
                        } else {
                            lastStashCst = null
                            super.visitLdcInsn(cst)
                        }
                    }

                    override fun visitFieldInsn(opcode: Int, owner: String, name: String, desc: String) {
                        if (className == owner && lastStashCst != null) {
                            var isContain = false
                            for (field in staticFields) {
                                if (field.name == name) {
                                    isContain = true
                                    break
                                }
                            }
                            if (!isContain) {
                                for (field in staticFinalFields) {
                                    if (field.name == name && field.value == null) {
                                        field.value = lastStashCst
                                        break
                                    }
                                }
                            }
                        }
                        lastStashCst = null
                        super.visitFieldInsn(opcode, owner, name, desc)
                    }
                }
            }
            "<init>" -> {
                // Here init final(not static) and normal fields
                object : MethodVisitor(Opcodes.ASM9, mv) {
                    private val delegate = mv
                    override fun visitLdcInsn(cst: Any?) {
                        // We don't care about whether the field is final or normal
                        if (cst is String && canEncrypted(cst)) {
                            encryptAndWrite(cst, delegate)
                        } else {
                            super.visitLdcInsn(cst)
                        }
                    }
                }
            }
            else -> {
                object : MethodVisitor(Opcodes.ASM9, mv) {
                    private val delegate = mv

                    override fun visitLdcInsn(cst: Any?) {
                        if (cst is String && canEncrypted(cst)) {
                            // If the value is a static final field (const val in Kotlin)
                            for (field in staticFinalFields) {
                                if (cst == field.value) {
                                    super.visitFieldInsn(Opcodes.GETSTATIC, className, field.name, ClassStringField.STRING_DESC)
                                    return
                                }
                            }
                            // If the value is a final field (not static)
                            for (field in finalFields) {
                                // if the value of a final field is null, we ignore it
                                if (cst == field.value) {
                                    super.visitVarInsn(Opcodes.ALOAD, 0)
                                    super.visitFieldInsn(Opcodes.GETFIELD, className, field.name, "Ljava/lang/String;")
                                    return
                                }
                            }
                            // local variables
                            encryptAndWrite(cst, delegate)
                            return
                        }
                        super.visitLdcInsn(cst)
                    }
                }
            }
        }
        return mv
    }

    override fun visitEnd() {
        if (!ignoreClass && !isClInitExists && staticFinalFields.isNotEmpty()) {
            val mv = super.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null)
            mv.visitCode()
            // Here init static final fields.
            for (field in staticFinalFields) {
                val fieldValue = field.value
                if (!canEncrypted(fieldValue) || fieldValue == null) {
                    continue
                }
                encryptAndWrite(fieldValue, mv)
                mv.visitFieldInsn(Opcodes.PUTSTATIC, className, field.name, ClassStringField.STRING_DESC)
            }
            mv.visitInsn(Opcodes.RETURN)
            mv.visitMaxs(1, 0)
            mv.visitEnd()
        }
        super.visitEnd()
    }

    private fun canEncrypted(value: String?): Boolean {
        if (value == null || TextUtils.isEmptyAfterTrim(value)) {
            return false
        }
        if (value.length >= 65536 shr 2) {
            return false
        }

        // Skip strings used in annotations (cannot be encrypted)
        if (annotationStrings.contains(value)) {
            return false
        }

        // Skip Kotlin compiler-generated expressions and debug info
        // These patterns are used by Kotlin Intrinsics and must remain as LDC

        // Pattern 1: Method call expressions like "getName(...)", "findViewById(...)"
        if (value.contains("(...)")) {
            return false
        }

        // Pattern 2: Kotlin property access like "get-java", "<get-xxx>"
        if (value.startsWith("<get-") || value.startsWith("get-")) {
            return false
        }

        // Pattern 3: Kotlin class references like "<this>", "this$0"
        if (value.startsWith("<") && value.endsWith(">")) {
            return false
        }

        // Pattern 4: Kotlin synthetic names with $ like "this$0", "tmp$0"
        if (value.contains("$")) {
            return false
        }

        // Pattern 5: Very short debug strings (likely temporary variable names)
        if (value.length <= 3 && value.matches(Regex("^[a-z]+[0-9]*$"))) {
            return false
        }

        return stringBinderImpl.shouldBinder(value)
    }

    private fun encryptAndWrite(value: String, mv: MethodVisitor) {
        val key = keyGenerator.generate(value)
        val encryptValue = stringBinderImpl.encrypt(value, key)
        val result = instructionWriter.write(key, encryptValue, mv)
        logs.add("$value -> $result")
    }

    private fun getJavaClassName(): String? {
        return className?.replace('/', '.')
    }

    private abstract class InstructionWriter(protected val binderClassName: String) {
        abstract fun write(key: ByteArray, value: ByteArray, mv: MethodVisitor): String

        protected fun writeClass(mv: MethodVisitor, descriptor: String) {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, binderClassName, "decrypt", descriptor, false)
        }
    }

    private class Base64InstructionWriter(binderClassName: String) : InstructionWriter(binderClassName) {
        override fun write(key: ByteArray, value: ByteArray, mv: MethodVisitor): String {
            val base64Key = String(Base64.encode(key, Base64.DEFAULT))
            val base64Value = String(Base64.encode(value, Base64.DEFAULT))
            mv.visitLdcInsn(base64Value)
            mv.visitLdcInsn(base64Key)
            writeClass(mv, "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;")
            return base64Value
        }
    }

    private class ByteArrayInstructionWriter(binderClassName: String) : InstructionWriter(binderClassName) {
        override fun write(key: ByteArray, value: ByteArray, mv: MethodVisitor): String {
            pushArray(mv, value)
            pushArray(mv, key)
            writeClass(mv, "([B[B)Ljava/lang/String;")
            return value.contentToString()
        }

        private fun pushArray(mv: MethodVisitor, buffer: ByteArray) {
            pushNumber(mv, buffer.size)
            mv.visitIntInsn(Opcodes.NEWARRAY, Opcodes.T_BYTE)
            mv.visitInsn(Opcodes.DUP)
            for (i in buffer.indices) {
                pushNumber(mv, i)
                pushNumber(mv, buffer[i].toInt())
                mv.visitInsn(Type.BYTE_TYPE.getOpcode(Opcodes.IASTORE))
                if (i < buffer.size - 1) mv.visitInsn(Opcodes.DUP)
            }
        }

        private fun pushNumber(mv: MethodVisitor, value: Int) {
            when (value) {
                in -1..5 -> mv.visitInsn(Opcodes.ICONST_0 + value)
                in Byte.MIN_VALUE..Byte.MAX_VALUE -> mv.visitIntInsn(Opcodes.BIPUSH, value)
                in Short.MIN_VALUE..Short.MAX_VALUE -> mv.visitIntInsn(Opcodes.SIPUSH, value)
                else -> mv.visitLdcInsn(value)
            }
        }
    }
}
