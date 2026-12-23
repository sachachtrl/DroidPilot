package io.github.sachachtrl.droidpilot

import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Runs the real activity and collector against a simulated Android framework. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31, 36])
class MainActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `dashboard leads to the values read from the platform`() {
        waitForText("View details")
        compose.onNodeWithText("View details").performScrollTo().performClick()
        waitForText("Build fingerprint")
        compose.onNodeWithText(Build.VERSION.SDK_INT.toString()).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `about is reachable`() {
        compose.onNodeWithText("About").performClick()
        compose.onNodeWithText("Read-only").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `no Android permission is requested`() {
        val info = compose.activity.packageManager.getPackageInfo(
            compose.activity.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS,
        )
        val platformPermissions = info.requestedPermissions?.filter { it.startsWith("android.") }
        assertNull(platformPermissions?.firstOrNull())
    }

    private fun waitForText(text: String) = compose.waitUntil(10_000) {
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }
}
