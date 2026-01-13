pluginManagement {
    includeBuild("../build-settings")
}

plugins {
    id("example.settings")
}

rootProject.name = "build-logic"

include(":android-common")
include(":base")
include(":compose")
include(":kotlin-common")
include(":kotlin-mp-lib")
