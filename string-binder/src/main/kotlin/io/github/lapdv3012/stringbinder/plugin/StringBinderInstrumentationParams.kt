package io.github.lapdv3012.stringbinder.plugin

import com.android.build.api.instrumentation.InstrumentationParameters
import io.github.lapdv3012.stringbinder.StringBinderWrapper
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import java.lang.ref.WeakReference
import java.util.WeakHashMap

abstract class StringBinderInstrumentationParams : InstrumentationParameters {
    @get:Input
    abstract val applicationId: Property<String>

    @get:Input
    abstract val className: Property<String>
}

private class NonSerializableParams(
    val logs: MutableList<String>,
    val implementation: StringBinderWrapper
)

private val extensionForApplicationId = mutableMapOf<String, WeakReference<StringBinderExtension>>()
private val extensionNonSerializableParams = WeakHashMap<StringBinderExtension, NonSerializableParams>()

internal val StringBinderInstrumentationParams.extension
    get() = extensionForApplicationId[applicationId.get()]?.get()
        ?: throw IllegalStateException("Extension has not been registered with setParameters")

private val StringBinderInstrumentationParams.nonSerializableParameters
    get() = extension.let { extensionNonSerializableParams[it] }
        ?: throw IllegalStateException("runtimeParameters have not been registered with setParameters")

internal val StringBinderInstrumentationParams.logs get() = nonSerializableParameters.logs

internal val StringBinderInstrumentationParams.implementation get() = nonSerializableParameters.implementation

internal fun StringBinderInstrumentationParams.setParameters(
    applicationId: String,
    extension: StringBinderExtension,
    logs: MutableList<String>,
    className: String
) {
    this.applicationId.set(applicationId)
    this.className.set(className)
    extensionForApplicationId[applicationId] = WeakReference(extension)
    extensionNonSerializableParams[extension] = NonSerializableParams(
        logs = logs,
        implementation = StringBinderWrapper(extension.implementation)
    )

    logs.add("stringbinder impl: " + extension.implementation)
    logs.add("stringbinder mode: " + extension.mode)
    logs.add("stringbinder debug: " + extension.debug)
    logs.add("stringbinder debugLog: " + extension.debugLog)
    logs.add("stringbinder excludePackages: " + extension.excludePackages.joinToString(", "))
}