plugins {
    `kotlin-dsl`
    id("conventions")
}

gradlePlugin {
    plugins {
        create("androidCommonPlugin") {
            id = "example.android-common"
            implementationClass = "example.AndroidCommonPlugin"
        }
    }
}

dependencies {
    implementation(gradleApi())
    implementation(libs.android.api)
    compileOnly(libs.kotlin)
}
