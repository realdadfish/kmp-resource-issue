package example

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmDefaultMode
import org.jetbrains.kotlin.gradle.dsl.KotlinCommonCompilerOptions
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.jetbrains.kotlin.gradle.tasks.CompileUsingKotlinDaemon
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilerExecutionStrategy
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

// see also AndroidCommonPlugin, JAVA_VERSION
internal val JAVA_VERSION = JavaVersion.VERSION_21

class KotlinCommonPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit =
        target.run {
            plugins.withId("com.android.base") {
                extensions.findByType(CommonExtension::class.java)?.let { extension ->
                    configureAndroid(extension)
                }
            }

            plugins.withId("org.jetbrains.kotlin.multiplatform") {
                configureMultiplatform()
            }
        }
}

private fun Project.configureAndroid(commonExtension: CommonExtension) {
    plugins.apply("com.google.devtools.ksp")

    commonExtension.sourceSets.apply {
        named("main") {
            java.directories += "src/main/kotlin"
        }
        named("test") {
            java.directories += "src/test/kotlin"
        }
    }

    commonConfiguration()
}

private fun Project.configureMultiplatform() {
    plugins.apply("com.google.devtools.ksp")
    configure<KotlinMultiplatformExtension> {
        applyDefaultHierarchyTemplate()
        jvm("desktop")
    }
    fixKspIssue()
    commonConfiguration()
}

// workaround for task dependency issue mentioned in https://github.com/google/ksp/issues/2476
private fun Project.fixKspIssue() {
    tasks.named { it == "kspAndroidMain" }.configureEach {
        dependsOn(tasks.named("extractAndroidMainAnnotations"))
    }
}

private fun Project.commonConfiguration() {
    extensions.getByType(KotlinProjectExtension::class.java).apply {
        jvmToolchain {
            languageVersion.set(JavaLanguageVersion.of(JAVA_VERSION.majorVersion))
        }
        sourceSets.all {
            // not needed for the compiler, but to let the IDE not issue errors when using opt-in APIs
            OPT_INS.forEach { optIn -> languageSettings.optIn(optIn) }
        }
    }

    tasks.withType<CompileUsingKotlinDaemon>().configureEach {
        // In order to manage memory consumption in build environment
        // https://kotlinlang.org/docs/gradle-compilation-and-caches.html#defining-kotlin-compiler-execution-strategy
        // To get incremental compilation running in this mode, the new Build Tools API (BTA) has to be
        // configured in gradle.properties
        // see https://kotlinlang.org/docs/whatsnew22.html#improved-in-process-compiler-execution-strategy
        compilerExecutionStrategy.set(KotlinCompilerExecutionStrategy.IN_PROCESS)
    }

    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            // Let default interface methods be compiled down to the JVM level, without bridging code
            jvmDefault.set(JvmDefaultMode.NO_COMPATIBILITY)
        }
    }

    tasks.withType<KotlinCompilationTask<KotlinCommonCompilerOptions>>().configureEach {
        compilerOptions {
            languageVersion.set(KotlinVersion.KOTLIN_2_3)
            progressiveMode.set(true)
            allWarningsAsErrors.set(true)
            // For a full list of extra warnings, see https://kotlinlang.org/docs/whatsnew21.html#extra-compiler-checks
            // individually configurable via -Xwarning-level=DIAGNOSTIC:(error|warning|disabled) in freeCompilerArgs
            // While many of those are checked by Detekt as well, having the Compiler warn you (and break the build)
            // is much faster
            extraWarnings.set(true)
            freeCompilerArgs.addAll(
                // Treat nullability warnings with Java APIs as errors
                "-Xjsr305=strict",
                // See https://youtrack.jetbrains.com/issue/KT-68400
                "-Xsuppress-version-warnings",
                // Disabled extra warnings
                // This makes lambdas like setOnClickListener { ... } where v: View is omitted uglier
                "-Xwarning-level=UNUSED_ANONYMOUS_PARAMETER:disabled",
                // Needed because of https://youtrack.jetbrains.com/issue/CMP-7193
                "-Xwarning-level=REDUNDANT_VISIBILITY_MODIFIER:disabled",
                // Target of annotations on constructor properties, see https://youtrack.jetbrains.com/issue/KT-73255
                "-Xannotation-default-target=param-property",
                // Introduced in 2.2.0, see https://kotlinlang.org/docs/whatsnew22.html
                "-Xcontext-parameters",
                "-Xcontext-sensitive-resolution",
                "-Xannotation-target-all",
                "-Xnested-type-aliases",
                "-Xannotations-in-metadata"
            )
            optIn.addAll(OPT_INS)
        }
    }
}

private val OPT_INS =
    listOf(
        "kotlin.time.ExperimentalTime",
        "kotlin.uuid.ExperimentalUuidApi"
    )
