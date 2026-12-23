package io.github.lapdv3012.stringbinder.plugin

import com.android.build.api.instrumentation.AsmClassVisitorFactory
import com.android.build.api.instrumentation.ClassContext
import com.android.build.api.instrumentation.ClassData
import org.objectweb.asm.ClassVisitor

abstract class StringBinderTransform : AsmClassVisitorFactory<StringBinderInstrumentationParams> {

    override fun createClassVisitor(
        classContext: ClassContext,
        nextClassVisitor: ClassVisitor
    ): ClassVisitor {
        return with(parameters.get()) {
            ClassVisitorFactory.create(
                implementation, logs, extension.binderPackages, extension.kg, className.get(),
                classContext.currentClassData.className, extension.mode, nextClassVisitor,
                extension.excludePackages
            )
        }
    }

    override fun isInstrumentable(classData: ClassData): Boolean {
        return true
    }

}