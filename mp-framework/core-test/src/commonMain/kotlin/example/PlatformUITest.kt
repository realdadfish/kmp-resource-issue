@file:OptIn(ExperimentalTestApi::class)

package example

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import org.koin.core.module.Module
import org.koin.test.ClosingKoinTest

enum class UITestPlatform { Android, JvmDesktop }

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
expect abstract class PlatformUITest() : ClosingKoinTest {
    /**
     * The platform this test is executed upon
     */
    val platform: UITestPlatform

    abstract fun koinModules(): List<Module>

    /**
     * Sets the Composable content in a Koin-compatible way
     *
     * See https://github.com/InsertKoinIO/koin/issues/1557
     */
    fun ComposeUiTest.setKoinContent(content: @Composable () -> Unit)
}
