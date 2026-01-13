plugins {
    id("org.gradle.java-gradle-plugin")
    kotlin("jvm")
}

dependencies {
    "implementation"("org.jetbrains.kotlin:kotlin-gradle-plugin:$embeddedKotlinVersion")
}
