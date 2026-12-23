package io.github.lapdv3012.stringbinder.plugin

import com.android.build.api.instrumentation.FramesComputationMode
import com.android.build.api.instrumentation.InstrumentationScope
import com.android.build.api.variant.AndroidComponentsExtension
import com.android.build.gradle.AppExtension
import com.android.build.gradle.BaseExtension
import com.android.build.gradle.LibraryExtension
import groovy.xml.XmlParser
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader

class StringBinderPlugin : Plugin<Project> {

    companion object {
        private const val PLUGIN_NAME = "stringbinder"
    }

    private fun forEachVariant(
        extension: BaseExtension,
        action: (com.android.build.gradle.api.BaseVariant) -> Unit
    ) {
        when (extension) {
            is AppExtension -> extension.applicationVariants.all(action)
            is LibraryExtension -> {
                extension.libraryVariants.all(action)
            }

            else -> throw GradleException(
                "StringBinder plugin must be used with android app," +
                        "library or feature plugin"
            )
        }
    }

    override fun apply(project: Project) {
        project.extensions.create(PLUGIN_NAME, StringBinderExtension::class.java)
        val extension = project.extensions.findByType(BaseExtension::class.java)
            ?: throw GradleException("StringBinder plugin must be used with android plugin")

        // Auto-add plugin as implementation dependency so generated code can access implementations
        project.afterEvaluate {
            val dep = project.dependencies.create("io.github.lapdv3012:stringbinder:1.0.0") as org.gradle.api.artifacts.ExternalModuleDependency
            dep.isTransitive = false  // Exclude all transitive dependencies to avoid conflicts
            project.dependencies.add("implementation", dep)
        }

        // Track all variant logs
        val allVariantLogs = mutableMapOf<String, MutableList<String>>()

        val androidComponents = project.extensions.getByType(AndroidComponentsExtension::class.java)
        androidComponents.onVariants { variant ->
            // Check stringbinder extension
            val stringBinder = project.extensions.getByType(StringBinderExtension::class.java)
            if (!stringBinder.enable) {
                return@onVariants
            }

            // Setup log file if debugLog is enabled
            if (stringBinder.debugLog) {
                val logDir = File(project.buildDir, "outputs/logs")
                logDir.mkdirs()
                val logFile = File(logDir, "stringbinder-${variant.name}.txt")
                // Clear previous log file
                if (logFile.exists()) {
                    logFile.delete()
                }
                io.github.lapdv3012.stringbinder.plugin.utils.Log.setDebug(true)
                io.github.lapdv3012.stringbinder.plugin.utils.Log.setLogFile(logFile)
                project.logger.lifecycle("StringBinder debug log will be written to: ${logFile.absolutePath}")
            }
            var applicationId: String? = null
            // We must get the package name to generate <package name>.StringBinder.java
            // Priority: AndroidManifest -> namespace -> stringbinder.packageName
            val manifestFile = project.file("src/main/AndroidManifest.xml")
            if (manifestFile.exists()) {
                val parsedManifest = XmlParser().parse(
                    InputStreamReader(FileInputStream(manifestFile), "utf-8")
                )
                if (!manifestFile.exists()) {
                    throw IllegalArgumentException("Failed to parse file $manifestFile")
                }
                applicationId = parsedManifest.attribute("package")?.toString()
            }
            if (applicationId.isNullOrEmpty()) {
                applicationId = extension.namespace
            }
            if (applicationId.isNullOrEmpty()) {
                applicationId = stringBinder.packageName
            }
            if (applicationId.isNullOrEmpty()) {
                throw IllegalArgumentException("Unable to resolve applicationId")
            }

            val logs = mutableListOf<String>()
            allVariantLogs[variant.name] = logs
            variant.instrumentation.transformClassesWith(
                StringBinderTransform::class.java,
                InstrumentationScope.PROJECT
            ) { params ->
                params.setParameters(
                    applicationId,
                    stringBinder,
                    logs,
                    "$applicationId.${SourceGeneratingTask.BINDER_CLASS_NAME}"
                )
            }
            variant.instrumentation.setAsmFramesComputationMode(
                FramesComputationMode.COMPUTE_FRAMES_FOR_INSTRUMENTED_METHODS
            )

            // TODO This will not work on Gradle 9.0
            forEachVariant(extension) {
                val generateTaskName = "generateStringBinder${
                    it.name.toString()
                        .replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase() else ch.toString() }
                }"
                if (project.getTasksByName(generateTaskName, true).isNotEmpty()) {
                    return@forEachVariant
                }
                val stringBinderDir = File(
                    project.rootDir, "generated" +
                        File.separatorChar + "source" + File.separatorChar + "stringBinder" + File.separatorChar + it.name.toString()
                    .replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase() else ch.toString() }
                    .lowercase())
                val provider = project.tasks.register(
                    generateTaskName,
                    SourceGeneratingTask::class.java
                ) { task ->
                    task.genDir.set(stringBinderDir)
                    task.applicationId.set(applicationId)
                    task.implementation.set(stringBinder.implementation)
                    task.mode.set(stringBinder.mode)
                }
                it.registerJavaGeneratingTask(provider, stringBinderDir)
            }
        }

        // Write logs to file after all transformations (register only once)
        project.gradle.buildFinished {
            // Write summary of classes
            val summaryFile = File(project.buildDir, "outputs/logs/stringbinder-summary.txt")
            try {
                summaryFile.parentFile?.mkdirs()
                val summary = buildString {
                    appendLine("=" .repeat(80))
                    appendLine("StringBinder Transformation Summary")
                    appendLine("=" .repeat(80))
                    appendLine()

                    val excludedClasses = ClassVisitorFactory.getExcludedClasses()
                    val encryptedClasses = ClassVisitorFactory.getEncryptedClasses()

                    appendLine("📋 EXCLUDED CLASSES (${excludedClasses.size} total)")
                    appendLine("-" .repeat(80))
                    if (excludedClasses.isEmpty()) {
                        appendLine("  (none)")
                    } else {
                        excludedClasses.sorted().forEach {
                            appendLine("  ✗ $it")
                        }
                    }
                    appendLine()

                    appendLine("🔒 ENCRYPTED CLASSES (${encryptedClasses.size} total)")
                    appendLine("-" .repeat(80))
                    if (encryptedClasses.isEmpty()) {
                        appendLine("  (none)")
                    } else {
                        encryptedClasses.sorted().forEach {
                            appendLine("  ✓ $it")
                        }
                    }
                    appendLine()
                    appendLine("=" .repeat(80))
                }
                summaryFile.writeText(summary)
                project.logger.lifecycle("StringBinder summary written to: ${summaryFile.absolutePath}")
            } catch (e: Exception) {
                project.logger.error("Failed to write StringBinder summary: ${e.message}")
            }

            // Write string mapping for each variant
            for ((variantName, logs) in allVariantLogs) {
                if (logs.isNotEmpty()) {
                    val printFile = File(project.buildDir, "outputs/logs/stringbinder-mapping-$variantName.txt")
                    try {
                        printFile.parentFile?.mkdirs()
                        val mappingContent = buildString {
                            appendLine("=" .repeat(80))
                            appendLine("StringBinder Mapping - Variant: $variantName")
                            appendLine("=" .repeat(80))
                            appendLine()
                            logs.forEach { appendLine(it) }
                        }
                        printFile.writeText(mappingContent)
                        project.logger.lifecycle("StringBinder mapping written to: ${printFile.absolutePath}")
                    } catch (e: Exception) {
                        project.logger.error("Failed to write StringBinder mapping: ${e.message}")
                    }
                }
            }

            io.github.lapdv3012.stringbinder.plugin.utils.Log.close()
            ClassVisitorFactory.reset()
        }
    }

}