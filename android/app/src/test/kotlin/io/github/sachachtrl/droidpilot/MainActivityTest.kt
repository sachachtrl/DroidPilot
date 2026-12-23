package io.github.sachachtrl.droidpilot

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.filterToOne
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Runs the real activity and collector against a simulated Android framework. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31, 36])
class MainActivityTest {
    /** Reproduces what a real device provides before the activity starts. */
    @get:Rule(order = 0)
    val device = object : ExternalResource() {
        @Suppress("DEPRECATION") // Sticky broadcasts are how Android itself publishes battery state.
        override fun before() {
            val context = RuntimeEnvironment.getApplication()
            shadowOf(context).grantPermissions(
                Manifest.permission.ACCESS_NETWORK_STATE,
                Manifest.permission.QUERY_ALL_PACKAGES,
            )
            context.sendStickyBroadcast(
                Intent(Intent.ACTION_BATTERY_CHANGED)
                    .putExtra(BatteryManager.EXTRA_LEVEL, 80)
                    .putExtra(BatteryManager.EXTRA_SCALE, 100),
            )
        }
    }

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `device shows the values read from the platform`() {
        openTab("Device")
        waitForText("Build fingerprint")
        compose.onNodeWithText(Build.VERSION.SDK_INT.toString()).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `without Shizuku the battery screen explains how to get more`() {
        openTab("Battery")
        waitForText("Consumption per app")
        compose.onNodeWithText("Extended access").performScrollTo().performClick()
        waitForText("Shizuku is not installed.")
    }

    @Test
    fun `network section opens`() {
        openTab("Network")
        waitForText("Refresh")
    }

    @Test
    fun `an app can be found and its details opened`() {
        val own = compose.activity.packageName
        openTab("Apps")
        waitForText("Search by name or package")
        compose.onNodeWithText("Search by name or package").performTextInput(own)
        waitForText(own)
        compose.onAllNodesWithText(own).filterToOne(!hasSetTextAction()).performClick()
        waitForText("Sensitive permissions granted")
        compose.onNodeWithText("QUERY_ALL_PACKAGES").performScrollTo().assertIsDisplayed()

        openTab("Apps")
        waitForText("Search by name or package")
    }

    @Test
    fun `security is summed up on the dashboard`() {
        waitForText("USB debugging")
        compose.onNodeWithText("USB debugging").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a report can be previewed before saving, and changing the choice discards it`() {
        compose.onNodeWithText("Create a report").performScrollTo().performClick()
        waitForText("Prepare the report")
        compose.onNodeWithText("Prepare the report").performScrollTo().performClick()
        waitForText("Save the file")
        compose.onNodeWithText("IP addresses and DNS servers").performScrollTo().performClick()
        compose.onNodeWithText("Save the file").assertDoesNotExist()
    }

    @Test
    fun `about is reachable from the dashboard`() {
        compose.onNodeWithText("About").performScrollTo().performClick()
        compose.onNodeWithText("Read-only").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `only documented permissions are requested`() {
        val info = compose.activity.packageManager.getPackageInfo(
            compose.activity.packageName,
            PackageManager.GET_PERMISSIONS,
        )
        assertEquals(
            setOf(
                Manifest.permission.ACCESS_NETWORK_STATE,
                Manifest.permission.QUERY_ALL_PACKAGES,
                "moe.shizuku.manager.permission.API_V23",
            ),
            info.requestedPermissions.orEmpty()
                .filterNot { it.startsWith(compose.activity.packageName) }
                .toSet(),
        )
    }

    private fun openTab(label: String) =
        compose.onNode(hasText(label) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected))
            .performClick()

    private fun waitForText(text: String) = compose.waitUntil(10_000) {
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }
}
