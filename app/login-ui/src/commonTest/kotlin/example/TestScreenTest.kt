@file:OptIn(ExperimentalTestApi::class)

package example

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import app.login_ui.generated.resources.Res
import app.login_ui.generated.resources.foo
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.junit.Test
import org.koin.core.module.Module

class TestScreenTest : PlatformUITest() {
    @Test
    fun `should find text`() {
        runComposeUiTest {

            setKoinContent {
                TestScreen()
            }

            onNodeWithText(i18n(Res.string.foo)).assertIsDisplayed()
        }
    }

    override fun koinModules(): List<Module> = emptyList()
}

fun i18n(res: StringResource, vararg args: Any): String = runBlocking { getString(res, *args) }
