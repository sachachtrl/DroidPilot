package io.github.sachachtrl.droidpilot.ui

import io.github.sachachtrl.droidpilot.collectors.apps.AppInfo
import io.github.sachachtrl.droidpilot.collectors.apps.AppPermission
import io.github.sachachtrl.droidpilot.core.Reading
import org.junit.Assert.assertEquals
import org.junit.Test

class SelectAppsTest {
    private val apps = listOf(
        app("Zebra", sensitive = 1),
        app("apple", sensitive = 0),
        app("Mango", sensitive = 3, system = true),
    )

    @Test
    fun `hides system apps and sorts by name ignoring case`() =
        assertEquals(listOf("apple", "Zebra"), select())

    @Test
    fun `sorts by sensitive access`() =
        assertEquals(listOf("Mango", "Zebra", "apple"), select(system = true, sensitive = true))

    @Test
    fun `searches names and packages`() {
        assertEquals(listOf("Zebra"), select(query = " zeb "))
        assertEquals(listOf("apple"), select(query = "org.apple"))
    }

    private fun select(query: String = "", system: Boolean = false, sensitive: Boolean = false) =
        selectApps(apps, query, system, sensitive).map { it.label }

    private fun app(label: String, sensitive: Int, system: Boolean = false) = AppInfo(
        packageName = "org.${label.lowercase()}",
        label = label,
        versionName = Reading.Available("1"),
        versionCode = 1,
        targetSdk = 37,
        isSystem = system,
        isEnabled = true,
        installedBy = Reading.Available("store"),
        firstInstalledMillis = 0,
        lastUpdatedMillis = 0,
        permissions = List(sensitive) { AppPermission("p$it", isGranted = true, isSensitive = true) },
    )
}
