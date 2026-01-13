package example

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import java.util.Optional

class ComposePlugin : Plugin<Project> {
    override fun apply(target: Project): Unit =
        target.run {
            pluginManager.withPlugin("com.android.base") {
                configureAndroidCompose()
            }
            pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
                configureMultiplatformCompose()
            }
        }
}

private fun Project.configureAndroidCompose() {
    pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

    // if the compose plugin is applied, the compiler also always requests a runtime to be present
    // refactor to use accessors when they become available (https://github.com/gradle/gradle/issues/15383)
    libs.ifPresent { libs ->
        dependencies {
            val composeRuntime = libs.findLibrary("androidx.compose.runtime").get()
            "compileOnly"(composeRuntime)
            "testCompileOnly"(composeRuntime)
            "androidTestCompileOnly"(composeRuntime)
        }
    }
}

private fun Project.configureMultiplatformCompose() {
    pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
    pluginManager.apply("org.jetbrains.compose")

    configure<KotlinMultiplatformExtension> {
        // if the compose plugin is applied, the compiler also always requests a runtime to be present
        // refactor to use accessors when they become available (https://github.com/gradle/gradle/issues/15383)
        libs.ifPresent { libs ->
            val composeRuntime = libs.findLibrary("androidx.compose.runtime").get()
            sourceSets.commonMain.dependencies {
                compileOnly(composeRuntime)
            }
            sourceSets.commonTest.dependencies {
                compileOnly(composeRuntime)
            }
        }
    }
}

private val Project.libs: Optional<VersionCatalog>
    get() = extensions.getByType(VersionCatalogsExtension::class.java).find("libs")
