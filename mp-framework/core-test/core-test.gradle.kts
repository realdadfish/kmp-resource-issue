plugins {
    id("example.kotlin-multiplatform-library")
    id("example.compose")
}

kotlin {
    androidLibrary {
        namespace = "example.core.test"
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.jetbrains.compose.components.resources)
            api(libs.kotlinx.datetime)
            api(libs.jetbrains.compose.ui.test)

            implementation(project.dependencies.platform(libs.koin.bom))
            api(libs.koin.core)
            api(libs.koin.test.junit4)
            implementation(libs.koin.test)
            implementation(libs.mockk)
            implementation(libs.assertk)
        }

        androidMain.dependencies {
            implementation(kotlin("test-junit"))
            implementation(libs.jetbrains.compose.components.resources)
            implementation(libs.androidx.compose.ui.test.junit4.android)
            implementation(libs.robolectric)
            implementation(libs.koin.androidx.compose)
        }

        desktopMain.dependencies {
            implementation(libs.koin.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
        }
    }
}
