@file:OptIn(ExperimentalTestApi::class)
// because of https://github.com/detekt/detekt/issues/7559
@file:Suppress("MatchingDeclarationName")

package example

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import io.mockk.mockkClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.koin.compose.KoinContext
import org.koin.core.module.Module
import org.koin.test.ClosingKoinTest
import org.koin.test.KoinTestRule
import org.koin.test.mock.MockProviderRule

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
actual abstract class PlatformUITest : ClosingKoinTest, LifecycleOwner {
    @get:Rule
    val koinTestRule =
        KoinTestRule.create {
            // Your KoinApplication instance here
            modules(koinModules())
        }

    @get:Rule
    val mockProvider =
        MockProviderRule.create { clazz ->
            // Your way to build a Mock here
            mockkClass(clazz)
        }

    actual val platform: UITestPlatform
        get() = UITestPlatform.JvmDesktop

    // see https://github.com/detekt/detekt/issues/8641
    @Suppress("UnusedPrivateProperty")
    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle = lifecycleRegistry

    actual abstract fun koinModules(): List<Module>

    actual fun ComposeUiTest.setKoinContent(content: @Composable () -> Unit) {
        runBlocking(Dispatchers.Main) {
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }

        setContent {
            LocalViewModelStoreOwnerProvider {
                KoinContext {
                    content()
                }
            }
        }
    }

    private class ComposeViewModelStoreOwner : ViewModelStoreOwner {
        override val viewModelStore: ViewModelStore = ViewModelStore()

        fun dispose() {
            viewModelStore.clear()
        }
    }

    /**
     * Return remembered [ViewModelStoreOwner] with the scope of current composable.
     */
    @Composable
    private fun rememberViewModelStoreOwner(): ViewModelStoreOwner {
        val viewModelStoreOwner = remember { ComposeViewModelStoreOwner() }
        DisposableEffect(viewModelStoreOwner) {
            onDispose { viewModelStoreOwner.dispose() }
        }
        return viewModelStoreOwner
    }

    @Composable
    private fun LocalViewModelStoreOwnerProvider(inner: @Composable () -> Unit) {
        val owner = rememberViewModelStoreOwner()
        CompositionLocalProvider(LocalViewModelStoreOwner provides owner, inner)
    }
}
