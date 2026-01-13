plugins {
    `kotlin-dsl`
    id("conventions")
}

gradlePlugin {
    plugins {
        create("kotlinCommonPlugin") {
            id = "example.kotlin-common"
            implementationClass = "example.KotlinCommonPlugin"
        }
    }
}

dependencies {
    implementation(libs.kotlin)
    implementation(libs.ksp)
    compileOnly(libs.android.api)
}
