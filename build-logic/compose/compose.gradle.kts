plugins {
    `kotlin-dsl`
    id("conventions")
}

gradlePlugin {
    plugins {
        create("composePlugin") {
            id = "example.compose"
            implementationClass = "example.ComposePlugin"
        }
    }
}

dependencies {
    implementation(libs.kotlin.plugin.compose)
    compileOnly(libs.kotlin)
    compileOnly(libs.android.api)
}
