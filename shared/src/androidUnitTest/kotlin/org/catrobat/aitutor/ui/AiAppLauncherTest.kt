package org.catrobat.aitutor.ui

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.catrobat.aitutor.domain.model.AiTutorErrorType
import org.catrobat.aitutor.domain.model.LaunchResult
import org.catrobat.aitutor.initComposeResourcesContext
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class AiAppLauncherTest {
    private lateinit var application: Application

    @BeforeTest
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        initComposeResourcesContext()
    }

    @Test
    fun `launchApp with packageName sends ACTION_SEND intent with NEW_TASK flag`() =
        runTest {
            val launcher = AiAppLauncher(application)

            val result = launcher.launchApp(prompt = "Hello AI", packageName = "com.test.ai")

            assertEquals(LaunchResult.Success, result)
            val startedIntent = shadowOf(application).nextStartedActivity
            assertNotNull(startedIntent)
            assertEquals(Intent.ACTION_SEND, startedIntent.action)
            assertEquals("text/plain", startedIntent.type)
            assertEquals("com.test.ai", startedIntent.`package`)
            assertEquals("Hello AI", startedIntent.getStringExtra(Intent.EXTRA_TEXT))
            assertTrue((startedIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
        }

    @Test
    fun `launchApp without packageName starts chooser intent with NEW_TASK flag`() =
        runTest {
            val launcher = AiAppLauncher(application)

            val result = launcher.launchApp(prompt = "Hello AI", packageName = null)

            assertEquals(LaunchResult.Success, result)
            val startedIntent = shadowOf(application).nextStartedActivity
            assertNotNull(startedIntent)
            assertEquals(Intent.ACTION_CHOOSER, startedIntent.action)
            assertTrue((startedIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
            @Suppress("DEPRECATION")
            val targetIntent = startedIntent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
            assertNotNull(targetIntent)
            assertEquals(Intent.ACTION_SEND, targetIntent.action)
            assertNull(targetIntent.`package`)
            assertEquals("Hello AI", targetIntent.getStringExtra(Intent.EXTRA_TEXT))
        }

    @Test
    fun `launchApp falls back to launch intent with NEW_TASK flag when ACTION_SEND fails`() =
        runTest {
            val packageName = "com.test.fallback"
            val component = ComponentName(packageName, "$packageName.MainActivity")
            val shadowPm = shadowOf(application.packageManager)
            shadowPm.addActivityIfNotPresent(component)
            shadowPm.addIntentFilterForActivity(
                component,
                IntentFilter(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                },
            )

            val startedIntents = mutableListOf<Intent>()
            val context =
                object : ContextWrapper(application) {
                    override fun startActivity(intent: Intent) {
                        if (intent.action == Intent.ACTION_SEND) {
                            throw ActivityNotFoundException("ACTION_SEND not supported")
                        }
                        startedIntents.add(intent)
                    }
                }
            val launcher = AiAppLauncher(context)

            val result = launcher.launchApp(prompt = "Hello AI", packageName = packageName)

            val errorResult = assertIs<LaunchResult.Error>(result)
            assertEquals(AiTutorErrorType.PROMPT_NOT_SENT_DIRECTLY, errorResult.error.type)
            assertEquals(1, startedIntents.size)
            val fallbackIntent = startedIntents.single()
            assertEquals(Intent.ACTION_MAIN, fallbackIntent.action)
            assertEquals(component, fallbackIntent.component)
            assertTrue((fallbackIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
        }

    @Test
    fun `launchApp returns COULD_NOT_LAUNCH_APP when ACTION_SEND fails and no launch intent exists`() =
        runTest {
            val context =
                object : ContextWrapper(application) {
                    override fun startActivity(intent: Intent) {
                        throw ActivityNotFoundException("No activity")
                    }
                }
            val launcher = AiAppLauncher(context)

            val result = launcher.launchApp(prompt = "Hello AI", packageName = "com.missing.app")

            val errorResult = assertIs<LaunchResult.Error>(result)
            assertEquals(AiTutorErrorType.COULD_NOT_LAUNCH_APP, errorResult.error.type)
        }

    @Test
    fun `launchApp returns COULD_NOT_LAUNCH_APP when fallback launch intent also throws`() =
        runTest {
            val packageName = "com.test.broken"
            val component = ComponentName(packageName, "$packageName.MainActivity")
            val shadowPm = shadowOf(application.packageManager)
            shadowPm.addActivityIfNotPresent(component)
            shadowPm.addIntentFilterForActivity(
                component,
                IntentFilter(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                },
            )

            val context =
                object : ContextWrapper(application) {
                    override fun startActivity(intent: Intent) {
                        throw SecurityException("Permission denied")
                    }
                }
            val launcher = AiAppLauncher(context)

            val result = launcher.launchApp(prompt = "Hello AI", packageName = packageName)

            val errorResult = assertIs<LaunchResult.Error>(result)
            assertEquals(AiTutorErrorType.COULD_NOT_LAUNCH_APP, errorResult.error.type)
        }

    @Test
    fun `launchApp returns NO_APP_FOUND when chooser fails and packageName is null`() =
        runTest {
            val context =
                object : ContextWrapper(application) {
                    override fun startActivity(intent: Intent) {
                        throw ActivityNotFoundException("No chooser")
                    }
                }
            val launcher = AiAppLauncher(context)

            val result = launcher.launchApp(prompt = "Hello AI", packageName = null)

            val errorResult = assertIs<LaunchResult.Error>(result)
            assertEquals(AiTutorErrorType.NO_APP_FOUND, errorResult.error.type)
        }
}
