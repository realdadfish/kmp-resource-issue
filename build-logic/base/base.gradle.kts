plugins {
    `kotlin-dsl`
    id("conventions")
}

gradlePlugin {
    plugins {
        create("base") {
            id = "example.base"
            implementationClass = "example.BasePlugin"
        }
    }
}
