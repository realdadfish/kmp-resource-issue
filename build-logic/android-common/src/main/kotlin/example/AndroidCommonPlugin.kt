package example

import com.android.build.api.dsl.ApkSigningConfig
import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.ApplicationVariantDimension
import com.android.build.api.dsl.CommonExtension
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.dsl.Lint
import com.android.build.api.dsl.Packaging
import com.android.build.api.dsl.TestedExtension
import com.android.build.api.variant.AndroidComponentsExtension
import com.android.build.api.variant.HasAndroidTest
import com.android.build.api.variant.HasUnitTest
import org.gradle.api.GradleException
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import java.io.File
import java.util.Properties

// see also KotlinCommonPlugin JAVA_VERSION
internal val JAVA_VERSION = JavaVersion.VERSION_21

class AndroidCommonPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit =
        target.run {
            plugins.withId("com.android.base") {
                extensions.findByType(CommonExtension::class.java)?.apply {
                    configureCommon(project)
                }
                extensions.findByType(TestedExtension::class.java)?.apply {
                    configureTested(project)
                }
                extensions.findByType(AndroidComponentsExtension::class.java)?.apply {
                    configureAndroidComponents(project)
                }

                extensions.findByType(ApplicationExtension::class.java)?.apply {
                    configureApplication(project)
                    configureAppTasks(project)
                }

                extensions.findByType(LibraryExtension::class.java)?.apply {
                    configureLibrary()
                }

                extensions.findByType(JavaPluginExtension::class.java)?.apply {
                    configureJava()
                }

                tasks.withType(JavaCompile::class.java) {
                    options.compilerArgs.addAll(
                        listOf(
                            "-Xlint:all",
                            // some older transitive artifacts might have been compiled with an older version
                            // of the JDK that spit out classfile issues, we ignore these here globally
                            // (see https://bugs.openjdk.org/browse/JDK-8190452)
                            "-Xlint:-classfile",
                            // not all annotations are generally used by annotation processors, so warning
                            // about every occurrence is really off the wall
                            // (see https://bugs.openjdk.org/browse/JDK-6999068)
                            "-Xlint:-processing",
                            // TODO CPA-21 we disable a few warnings that are not useful for us right now
                            "-Xlint:-rawtypes,-unchecked,-serial",
                            "-Werror",
                            // see https://dagger.dev/dev-guide/compiler-options#ignore-provision-key-wildcards
                            "-Adagger.ignoreProvisionKeyWildcards=ENABLED",
                            // see https://dagger.dev/dev-guide/compiler-options#usebindinggraphfix
                            "-Adagger.useBindingGraphFix=ENABLED"
                        )
                    )
                }
            }

            plugins.withId("com.android.kotlin.multiplatform.library") {
                extensions.findByType(KotlinMultiplatformExtension::class.java)?.apply {
                    (this as ExtensionAware).extensions.findByType(
                        KotlinMultiplatformAndroidLibraryTarget::class.java
                    )?.apply {
                        configureMultiplatformLibrary()
                    }
                }

                extensions.findByType(AndroidComponentsExtension::class.java)?.apply {
                    configureAndroidComponents(project)
                }
            }
        }
}

private fun TestedExtension.configureTested(project: Project) {
    testBuildType = project.obtainTestBuildType()
}

private fun Project.obtainTestBuildType(): String {
    val isAppModule = plugins.hasPlugin("com.android.application")
    // the debug build variant is disabled in non-app projects, i.e. libraries
    if (!isAppModule) return "release"
    return "qa"
}

private fun CommonExtension.configureCommon(project: Project) {
    compileSdk {
        version = release(project.compileSdk)
    }

    defaultConfig.minSdk {
        version = release(project.minSdk)
    }

    packaging.configure()

    buildFeatures.apply {
        viewBinding = true
        aidl = false
        shaders = false
    }

    compileOptions.apply {
        sourceCompatibility = JAVA_VERSION
        targetCompatibility = JAVA_VERSION
    }

    testOptions.apply {
        unitTests {
            // workaround for https://issuetracker.google.com/issues/411739086
            isIncludeAndroidResources =
                project.layout.projectDirectory.dir("src/test").asFile.exists() ||
                        project.layout.projectDirectory.dir("src/androidUnitTest").asFile.exists() ||
                        project.layout.projectDirectory.dir("src/commonTest").asFile.exists()
            isReturnDefaultValues = true
        }
        unitTests.all {
            it.jvmArgs(
                // ByteBuddy seems to have problems attaching to a test worker sometimes
                "-Djdk.attach.allowAttachSelf=true",
                // Another fix for com.sun.tools.attach.AttachNotSupportedException when running tests with mocks
                "-XX:+StartAttachListener"
            )
        }
    }
    lint.configure(project)
}

private fun AndroidComponentsExtension<*, *, *>.configureAndroidComponents(project: Project) {
    // disable the debug build variant in pure Android libraries, for speed purposes
    if (project.plugins.hasPlugin("com.android.library")) {
        beforeVariants(
            selector().withBuildType("debug")
        ) { builder ->
            builder.enable = false
        }
    }

    if (project.plugins.hasPlugin("com.android.application")) {
        if (project.findProperty("ignoreDebugBuildVariant") == "true") {
            beforeVariants { builder ->
                builder.enable = builder.buildType != "debug"
            }
        }
    }

    onVariants { variant ->
        // Manifest placeholders need to be replaced per dependent module, for tests, and for app modules
        // including the transitive dependency in question, see https://issuetracker.google.com/issues/187326576
        val manifestPlaceholders = mutableListOf(variant.manifestPlaceholders)
        if (variant is HasUnitTest) {
            (variant as HasUnitTest).unitTest?.manifestPlaceholders?.let {
                manifestPlaceholders.add(
                    it
                )
            }
        }
        if (variant is HasAndroidTest) {
            (variant as HasAndroidTest).androidTest?.manifestPlaceholders?.let {
                manifestPlaceholders.add(
                    it
                )
            }
        }

        manifestPlaceholders.forEach { placeholders ->
            // This is for io.github.kalinjul.kotlin.multiplatform:oidc-appsupport
            placeholders.put("oidcRedirectScheme", "android")
        }
    }
}

private fun ApplicationExtension.configureApplication(project: Project) {
    defaultConfig {
        targetSdk =
            if (project.hasProperty("targetSdk")) {
                Integer.parseInt(project.property("targetSdk") as String)
            } else {
                35
            }

        val rootProjectVersion = project.rootProject.version.toString()
        if (rootProjectVersion != Project.DEFAULT_VERSION) {
            versionName = rootProjectVersion
            versionCode = rootProjectVersion.toVersionCode()
        } else {
            project.logger.warn(
                "Version of rootProject ${project.rootProject} is unspecified, cannot set version for $project"
            )
        }
    }

    buildFeatures {
        buildConfig = true
    }

    installation {
        installOptions.add("-g")
    }

    signingConfigs {
        if (project.hasAllSigningProperties()) {
            create("common") {
                configureSigning(project)
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // TODO: can only be enabled in conjunction with minifyEnabled, and this does not quite work
            //   for process apps that run instrumentation tests, see https://issuetracker.google.com/issues/180428026
            // isShrinkResources = true
            defineOpenTelemetryBuildConfigFields(project, parameterPrefix = "prod")
        }
        create("qa") {
            initWith(buildTypes.getByName("release"))
            isDebuggable = true
            applicationIdSuffix = ".qa"
            matchingFallbacks += "release"
            versionNameSuffix = "-qa"
        }
        debug {
            isDefault = true
            // we deactivate the debug build type in library projects
            matchingFallbacks += "release"
            versionNameSuffix = "-debug"
        }
        all {
            // all variants are signed with the same keystore if signing parameters are given
            signingConfigs.findByName("common")?.let { commonSigningConfig ->
                signingConfig = commonSigningConfig
            }
        }
        named { it == "debug" || it == "qa" }.configureEach {
            defineOpenTelemetryBuildConfigFields(project, parameterPrefix = "dev")
        }
    }

    lint {
        checkDependencies = true
    }
}

private fun ApplicationVariantDimension.defineOpenTelemetryBuildConfigFields(
    project: Project,
    parameterPrefix: String
) {
    val otlpEndpoint =
        project.getOpenTelemetryParameter("$parameterPrefix.otel.exporter.otlp.endpoint")
    val otlpHeaders =
        project.getOpenTelemetryParameter("$parameterPrefix.otel.exporter.otlp.headers")
    buildConfigField(
        "String",
        "OTEL_EXPORTER_OTLP_ENDPOINT",
        if (otlpEndpoint == null) "null" else "\"$otlpEndpoint\""
    )
    buildConfigField(
        "String",
        "OTEL_EXPORTER_OTLP_HEADERS",
        if (otlpHeaders == null) "null" else "\"$otlpHeaders\""
    )
}

private fun String.toVersionCode(): Int {
    val pattern = Regex("(\\d+)\\.(\\d+)\\.(\\d+)")
    val result = pattern.find(this) ?: throw GradleException("Cannot parse $this")
    val (major, minor, patch) = result.destructured
    if (minor.toInt() > 99) {
        throw GradleException("Minor version exceeds maximum 99")
    }
    if (patch.toInt() > 99) {
        throw GradleException("Patch version exceeds maximum 99")
    }
    return "$major${minor.padStart(2, '0')}${patch.padStart(2, '0')}".toInt()
}

private fun Project.hasAllSigningProperties(): Boolean =
    project.hasProperty("android.injected.signing.store.file") &&
            project.hasProperty("android.injected.signing.store.password") &&
            project.hasProperty(
                "android.injected.signing.key.alias"
            ) &&
            project.hasProperty("android.injected.signing.key.password")

// Actually, the android.injected parameters should be automatically available and configure the signing
// options, but we're making this rather manually here again, for visibility and clarity
private fun ApkSigningConfig.configureSigning(project: Project) {
    storeFile =
        project.file(project.property("android.injected.signing.store.file") ?: error("impossible"))
    storePassword = project.property("android.injected.signing.store.password")?.toString()
    keyAlias = project.property("android.injected.signing.key.alias")?.toString()
    keyPassword = project.property("android.injected.signing.key.password")?.toString()
    enableV1Signing = true
    enableV2Signing = true
    enableV3Signing = true
    enableV4Signing = true
}

private fun LibraryExtension.configureLibrary() {
    if (testBuildType == "debug") {
        throw GradleException("android.testBuildType is set to 'debug', which we want to disable")
    }

    buildFeatures {
        // this is not needed in library projects, it's even misleading
        buildConfig = false
    }

    publishing {
        singleVariant("release")
    }
}

private fun KotlinMultiplatformAndroidLibraryTarget.configureMultiplatformLibrary() {
    compileSdk = project.compileSdk
    minSdk = project.minSdk

    withHostTest {
        isIncludeAndroidResources = true
    }

    lint.configure(project)
    packaging.configure()
}

private fun JavaPluginExtension.configureJava() {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(JAVA_VERSION.majorVersion))
    }
}

private fun configureAppTasks(project: Project) {
    project.tasks.named("lintSources").configure {
        dependsOn(project.tasks.named { it == "lintRelease" })
    }
}

private fun Project.getGitRoot(): String {
    var parent = rootProject.projectDir
    while (!File(parent, ".git").exists()) {
        parent = parent.parentFile
    }
    return parent.absolutePath
}

private fun Project.getLocalProperties(): Properties =
    Properties().apply {
        val file = File(getGitRoot(), "local.properties")
        if (file.exists()) {
            load(file.reader())
        }
    }

private var localProperties: Properties? = null

private fun Project.getOpenTelemetryParameter(parameter: String): String? {
    val properties = localProperties ?: getLocalProperties().also { localProperties = it }
    if (project.hasProperty(parameter)) {
        return project.findProperty(parameter) as String
    } else if (properties.containsKey(parameter)) {
        project.logger.info("Found $parameter in local.properties")
        return properties[parameter] as String
    } else {
        project.logger.info("OpenTelemetry parameter $parameter is not set")
        return null
    }
}

private fun Packaging.configure() {
    resources.pickFirsts.addAll(
        listOf(
            "META-INF/DEPENDENCIES.txt",
            "META-INF/LICENSE.txt",
            "META-INF/NOTICE.txt",
            "META-INF/NOTICE",
            "META-INF/NOTICE.md",
            "META-INF/LICENSE",
            "META-INF/LICENSE-notice.md",
            "META-INF/LICENSE.md",
            "META-INF/DEPENDENCIES",
            "META-INF/notice.txt",
            "META-INF/license.txt",
            "META-INF/dependencies.txt",
            "META-INF/LGPL2.1",
            "META-INF/INDEX.LIST",
            "META-INF/spring.factories",
            "META-INF/spring.schemas",
            "META-INF/spring.handlers",
            "META-INF/spring.tooling",
            "META-INF/versions/9/OSGI-INF/MANIFEST.MF",
            "changelog.txt",
            "notice.txt",
            "readme.txt",
            "license.txt",
            "licenses/javolution.license.TXT"
        )
    )
}

private fun Lint.configure(project: Project) {
    val lintConfigFile = project.rootProject.file("lint.xml")
    if (lintConfigFile.exists()) {
        lintConfig = lintConfigFile
    }
    val baselineFile = project.file("lint-baseline.xml")
    if (baselineFile.exists()) {
        baseline = baselineFile
    }
    abortOnError = true
    warningsAsErrors = true
}

private val Project.compileSdk: Int
    get() =
        if (hasProperty("compileSdk")) {
            Integer.parseInt(property("compileSdk") as String)
        } else {
            36
        }

private val Project.minSdk: Int
    get() =
        if (project.hasProperty("minSdk")) {
            Integer.parseInt(project.property("minSdk") as String)
        } else {
            29
        }
