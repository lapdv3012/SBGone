package io.github.lapdv3012.stringbinder.plugin;

import org.gradle.api.DefaultTask
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import java.io.File
import javax.inject.Inject

@CacheableTask
abstract class SourceGeneratingTask @Inject constructor(): DefaultTask() {
    companion object {
        const val BINDER_CLASS_NAME = "StringBinder"
    }

    @get:Input
    abstract val genDir: Property<File>
    @get:Input
    abstract val applicationId: Property<String>
    @get:Input
    abstract val implementation: Property<String>
    @get:Input
    abstract val mode: Property<StringBinderMode>

    @TaskAction
    fun injectSource() {

        if (!genDir.get().exists()) {
            genDir.get().mkdirs()
        }

        val outputFile = File(genDir.get(), applicationId.get().replace('.', File.separatorChar) + File.separator + "StringBinder.java")
        StringBinderClassGenerator.generate(outputFile, applicationId.get(), BINDER_CLASS_NAME,
            implementation.get(), mode.get())
    }

}