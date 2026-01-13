package example

import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.ComponentMetadataContext
import org.gradle.api.artifacts.ComponentMetadataRule

// Unless the Android Backport is processed, remove org.threeten as transitive dependency from
// all individual dependencies that we have in the project, to avoid duplicate class errors.
@CacheableRule
abstract class FixThreeTenDuplicatesRule : ComponentMetadataRule {
    override fun execute(context: ComponentMetadataContext) {
        if (context.details.id.group != "com.jakewharton.threetenabp") {
            context.details.allVariants {
                withDependencies {
                    removeAll {
                        it.group == "org.threeten"
                    }
                }
            }
        }
    }
}
