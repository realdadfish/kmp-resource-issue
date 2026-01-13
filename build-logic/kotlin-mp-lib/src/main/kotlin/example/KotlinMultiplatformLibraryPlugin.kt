package example

import org.gradle.api.Plugin
import org.gradle.api.Project

class KotlinMultiplatformLibraryPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit =
        target.run {
            plugins.apply {
                apply("example.base")
                apply("org.jetbrains.kotlin.multiplatform")
                apply("com.android.kotlin.multiplatform.library")
                apply("example.kotlin-common")
                apply("example.android-common")
            }
        }
}
