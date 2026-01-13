package example

import org.gradle.api.Plugin
import org.gradle.api.initialization.ProjectDescriptor
import org.gradle.api.initialization.Settings
import org.gradle.api.initialization.resolve.RepositoriesMode
import org.gradle.api.invocation.Gradle
import org.gradle.caching.http.HttpBuildCache
import org.gradle.kotlin.dsl.extra
import org.gradle.kotlin.dsl.provideDelegate
import org.gradle.kotlin.dsl.remote
import java.io.File
import java.net.URI
import java.util.Properties

class SettingsPlugin : Plugin<Settings> {
    @Suppress("UnstableApiUsage")
    override fun apply(settings: Settings) {
        settings.enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")
        settings.dependencyResolutionManagement {
            repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
            repositories {
                mavenCentral()
                google()
                mavenLocal()
            }
        }

        val projectRoot = settings.projectRootDir
        settings.includeBuild(File(projectRoot, "build-logic"))
        settings.dependencyResolutionManagement {
            versionCatalogs {
                create("libs") {
                    from(settings.layout.settingsDirectory.files("$projectRoot/gradle/libs.versions.toml"))
                }
            }
        }

        settings.pluginManagement {
            repositories {
                mavenCentral()
                google()
                mavenLocal()
                gradlePluginPortal()
            }
        }

        settings.gradle.settingsEvaluated {
            rootProject.setModuleBuildFileName()
        }

        settings.buildCache {
            local {
                directory = File(settings.projectRootDir, ".gradle/build-cache")
            }
        }
    }

    private fun ProjectDescriptor.setModuleBuildFileName() {
        buildFileName = moduleBuildFileName
        children.forEach { it.setModuleBuildFileName() }
    }

    private val ProjectDescriptor.moduleBuildFileName: String
        get() =
            when {
                File(projectDir, "$name.gradle.kts").exists() -> "$name.gradle.kts"
                else -> error("No Gradle build file found for $name")
            }

    private val Settings.projectRootDir: File
        get() = rootProject.projectDir.gradleProjectRoot

    private val File.gradleProjectRoot: File
        get() =
            parentFile?.let {
                if (File(it, "settings.gradle.kts").exists()) {
                    it.gradleProjectRoot
                } else {
                    null
                }
            } ?: this
}
