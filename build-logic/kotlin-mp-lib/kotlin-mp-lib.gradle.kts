plugins {
    `kotlin-dsl`
    id("conventions")
}

gradlePlugin {
    plugins {
        create("kotlinMultiplatformLibraryPlugin") {
            id = "example.kotlin-multiplatform-library"
            implementationClass = "example.KotlinMultiplatformLibraryPlugin"
        }
    }
}

dependencies {
    implementation(gradleKotlinDsl())
    implementation(project(":base"))
    implementation(project(":android-common"))
    implementation(project(":kotlin-common"))

    implementation(libs.android)
    implementation(libs.kotlin)
    implementation(libs.compose.multiplatform)
}
