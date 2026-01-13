plugins {
    id("example.kotlin-multiplatform-library")
    id("example.compose")
}
kotlin {
    androidLibrary {
        namespace = "example.app.login.ui"
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.jetbrains.compose.ui.tooling.preview)
            implementation(libs.androidx.activity.compose)
        }

        commonMain.dependencies {
            implementation(libs.jetbrains.lifecycle.viewmodel.compose)
            implementation(libs.jetbrains.compose.components.resources)
            implementation(libs.jetbrains.compose.foundation)
            implementation(libs.jetbrains.compose.ui.tooling.preview)
            implementation(libs.jetbrains.compose.material)
        }

        commonTest.dependencies {
            implementation("example.multiplatform.framework:core-test")
            implementation(kotlin("test-common"))
            implementation(kotlin("test-annotations-common"))

            implementation(kotlin("test"))
            implementation(libs.jetbrains.compose.ui.test)
            implementation(project.dependencies.platform(libs.koin.bom))
        }

        desktopTest.dependencies {
            implementation(libs.jetbrains.compose.ui.test.junit4)
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
        }
    }
}
