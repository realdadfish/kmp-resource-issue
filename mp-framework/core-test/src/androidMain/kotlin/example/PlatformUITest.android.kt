@file:OptIn(ExperimentalTestApi::class, ExperimentalResourceApi::class, KoinExperimentalAPI::class)
// because of https://github.com/detekt/detekt/issues/7559
@file:Suppress("MatchingDeclarationName")

package example

import android.app.Application
import android.content.ContentProvider
import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.test.core.app.ApplicationProvider
import io.mockk.mockkClass
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.PreviewContextConfigurationEffect
import org.junit.Before
import org.junit.Rule
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.koin.androidx.compose.KoinAndroidContext
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.module.Module
import org.koin.test.ClosingKoinTest
import org.koin.test.KoinTestRule
import org.koin.test.mock.MockProviderRule
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowPixelCopy

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
@RunWith(RobolectricTestRunner::class)
@Config(
    qualifiers = "w360dp-h640dp-320dpi",
    manifest = Config.NONE,
    // do not use the Application class registered in the manifest, as this starts Koin
    application = Application::class,
    // because of https://github.com/robolectric/robolectric/issues/8071
    shadows = [ShadowPixelCopy::class]
)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
actual abstract class PlatformUITest : ClosingKoinTest {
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

    @get:Rule(order = 1)
    val addActivityToRobolectricRule =
        object : TestWatcher() {
            override fun starting(description: Description?) {
                super.starting(description)
                val appContext: Application = ApplicationProvider.getApplicationContext()
                val activityInfo =
                    ActivityInfo().apply {
                        name = ComponentActivity::class.java.name
                        packageName = appContext.packageName
                    }
                shadowOf(appContext.packageManager).addOrUpdateActivity(activityInfo)
            }
        }

    actual val platform: UITestPlatform
        get() = UITestPlatform.Android

    actual abstract fun koinModules(): List<Module>

    actual fun ComposeUiTest.setKoinContent(content: @Composable () -> Unit) {
        setContent {
            KoinAndroidContext {
                ProvideAndroidContextToComposeResource()
                content()
            }
        }
    }

    // TODO: Workaround for https://youtrack.jetbrains.com/issue/CMP-6612
    @Composable
    private fun ProvideAndroidContextToComposeResource() {
        CompositionLocalProvider(LocalInspectionMode provides true) {
            PreviewContextConfigurationEffect()
        }
    }

    // Configures Compose's AndroidContextProvider to access resources in tests.
    // See https://youtrack.jetbrains.com/issue/CMP-6612
    @Before
    fun setupAndroidContextProvider() {
        val type = findAndroidContextProvider() ?: return
        Robolectric.setupContentProvider(type)
    }

    private fun findAndroidContextProvider(): Class<ContentProvider>? {
        val providerClassName = "org.jetbrains.compose.resources.AndroidContextProvider"
        return try {
            @Suppress("UNCHECKED_CAST")
            Class.forName(providerClassName) as Class<ContentProvider>
        } catch (_: ClassNotFoundException) {
            // Tests that don't depend on Compose will not have the provider class in classpath and will get
            // ClassNotFoundException. Skip configuring the provider for them.
            null
        }
    }
}
