pluginManagement {
    includeBuild("../build-settings")
    includeBuild("../build-logic")
}

plugins {
    id("example.settings")
}

rootProject.name = "mp-framework"

include(":core-test")
