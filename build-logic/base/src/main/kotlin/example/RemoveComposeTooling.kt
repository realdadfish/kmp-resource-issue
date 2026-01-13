package example

import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.ComponentMetadataContext
import org.gradle.api.artifacts.ComponentMetadataRule

// Since all our Android libraries only have a single - the `release` - build type, we have
// to remove the ui-tooling from the dependency set of app modules to avoid having this
// leak into production. This also means that we can't have compose previews in app modules,
// but we shouldn't have any Compose code in app modules anyways.
@CacheableRule
abstract class RemoveComposeTooling : ComponentMetadataRule {
    override fun execute(context: ComponentMetadataContext) {
        context.details.allVariants {
            withDependencies {
                removeAll {
                    it.group == "androidx.compose.ui" && it.name == "ui-tooling"
                }
            }
        }
    }
}
