import java.net.URI

plugins {
    id("org.gradle.maven-publish")
}

group = "example"

configure<PublishingExtension> {

    // publish all publications without platform dependencies
    publications.all {
        this as MavenPublication
        versionMapping {
            usage("java-api") {
                fromResolutionResult()
            }
            usage("java-runtime") {
                fromResolutionResult()
            }
        }
        // TODO re-organise internal platforms if we keep publishing of artifacts
        //  https://github.com/gradle/gradle/issues/10861
        pom.withXml {
            val root = asNode()
            val nodes = root["dependencyManagement"] as groovy.util.NodeList
            if (nodes.isNotEmpty()) {
                root.remove(nodes.first() as groovy.util.Node)
            }
        }
    }
}

tasks.withType<GenerateModuleMetadata> {
    enabled = false
}

@Suppress("RecursivePropertyAccessor")
val Gradle.root: Gradle
    get() = if (parent != null) (parent as Gradle).root else this
