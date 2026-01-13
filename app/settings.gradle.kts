pluginManagement {
    includeBuild("../build-settings")
    includeBuild("../build-logic")
}

plugins {
    id("example.settings")
}

includeBuild("../mp-framework")

rootProject.name = "app"

include(":login-ui")
