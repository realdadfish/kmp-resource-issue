import java.net.URI

plugins {
    `kotlin-dsl`
}

val javaVersion = JavaLanguageVersion.of(21)

java {
    toolchain {
        languageVersion.set(javaVersion)
    }
}


repositories {
    gradlePluginPortal()
}
gradlePlugin {
    plugins {
        create("settingsPlugin") {
            id = "example.settings"
            implementationClass = "example.SettingsPlugin"
        }
    }
}
