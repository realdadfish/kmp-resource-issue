@file:Suppress("UnstableApiUsage")

package example

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.bundling.Jar
import org.gradle.kotlin.dsl.all
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.exclude

class BasePlugin : Plugin<Project> {
    override fun apply(target: Project): Unit =
        target.run {
            tasks.withType(Copy::class.java).configureEach {
                duplicatesStrategy = DuplicatesStrategy.INCLUDE
            }
            tasks.withType(Jar::class.java).configureEach {
                duplicatesStrategy = DuplicatesStrategy.INCLUDE
            }

            dependencies {
                components {
                    all<FixThreeTenDuplicatesRule>()
                    all<RemoveComposeTooling>()
                }

                modules {
                    module("org.mapstruct:mapstruct-jdk8") {
                        replacedBy(
                            "org.mapstruct:mapstruct",
                            "Use relocated artifact"
                        )
                    }
                }
            }

            extensions.getByType(VersionCatalogsExtension::class.java).find("libs").ifPresent { libs ->
                configurations.all {
                    resolutionStrategy {
                        // TODO: We use an older patched version of Roborazzi that enforces an older espresso
                        //  version; remove once https://github.com/takahirom/roborazzi/pull/293 is merged
                        force("androidx.test.espresso:espresso-core:3.6.1")

                        // ensure that we don't rely on (cached) SNAPSHOT versions; this breaks configuration cache obviously,
                        // therefore we only enable it on CI by default
                        if ("true" == System.getenv("CI")) {
                            cacheChangingModulesFor(0, "seconds")
                            cacheDynamicVersionsFor(0, "seconds")
                        }

                        exclude(group = "io.netty", module = "netty-handler")

                        eachDependency {
                            // Two outdated dependencies that are drawn in from Googles UTP tooling for Gradle
                            if (requested.group == "com.google.protobuf" && (
                                    requested.name == "protobuf-java" ||
                                        requested.name == "protobuf-java-util"
                                )
                            ) {
                                useVersion("3.25.5")
                                because("Snyk finding")
                            }
                            if (requested.group == "io.netty" && (
                                    requested.name == "netty-codec-http" ||
                                        requested.name == "netty-codec-http2"
                                )
                            ) {
                                useVersion("4.1.129.Final")
                                because("Snyk finding")
                            }

                            // ParcelOS comes with outdated jackson versions, align them with ours
                            val jacksonVersion = libs.findVersion("jackson").get()
                            if (requested.group == "com.fasterxml.jackson.core" &&
                                requested.name != "jackson-annotations"
                            ) {
                                useVersion(jacksonVersion.toString())
                                because("Snyk finding")
                            }
                            val jacksonAnnotationsVersion = libs.findVersion("jackson.annotations").get()
                            if (requested.group == "com.fasterxml.jackson.core" &&
                                requested.name == "jackson-annotations"
                            ) {
                                useVersion(jacksonAnnotationsVersion.toString())
                                because("Snyk finding")
                            }

                            val composeVersion = libs.findVersion("androidx.compose").get()
                            if (requested.group == "androidx.compose.runtime") {
                                useVersion(composeVersion.toString())
                                because("Override transitive dependency constraints")
                            }

                            val okHttpVersion = libs.findVersion("okhttp3").get()
                            if (requested.group == "com.squareup.okhttp3") {
                                useVersion(okHttpVersion.toString())
                                because("Override transitive dependency - Snyk finding")
                            }
                        }
                    }
                }
            }

            // The core-logging-slf4j module is registered as an SLF4J provider, if it is in a classpath, which might
            // be undesired in the test classes
            configurations.findByName("testImplementation")?.exclude(module = "core-logging-slf4j")

            // this base task is executed in the "Lint sources" pipeline step and Linters register
            // themselves as a dependency on it to be executed within this step
            tasks.register("lintSources") {
                group = "Formatting"
                description = "Lint compilable sources"
            }

            // this base task can be used to reformat sources of any kind and Linters register
            // themselves as a dependency on it to be executed
            tasks.register("formatSources") {
                group = "Formatting"
                description = "Auto-format compilable sources"
            }
        }
}
