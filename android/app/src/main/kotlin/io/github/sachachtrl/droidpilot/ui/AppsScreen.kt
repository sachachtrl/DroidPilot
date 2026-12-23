package io.github.sachachtrl.droidpilot.ui

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sachachtrl.droidpilot.R
import io.github.sachachtrl.droidpilot.collectors.apps.AppInfo
import io.github.sachachtrl.droidpilot.collectors.apps.AppPermission
import io.github.sachachtrl.droidpilot.core.Reading
import java.util.Date

internal fun selectApps(
    apps: List<AppInfo>,
    query: String,
    includeSystem: Boolean,
    mostSensitiveFirst: Boolean,
): List<AppInfo> {
    val byName = compareBy(String.CASE_INSENSITIVE_ORDER, AppInfo::label)
    val order = if (mostSensitiveFirst) {
        compareByDescending(AppInfo::grantedSensitiveCount).then(byName)
    } else {
        byName
    }
    val text = query.trim()
    return apps
        .filter { includeSystem || !it.isSystem }
        .filter { it.label.contains(text, true) || it.packageName.contains(text, true) }
        .sortedWith(order)
}

@Composable
fun AppsScreen(
    state: CollectorState<List<AppInfo>>,
    onRefresh: () -> Unit,
    onOpenApp: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var includeSystem by rememberSaveable { mutableStateOf(false) }
    var mostSensitiveFirst by rememberSaveable { mutableStateOf(false) }
    val all = (state.result as? Reading.Available)?.value?.data.orEmpty()
    val shown = remember(all, query, includeSystem, mostSensitiveFirst) {
        selectApps(all, query, includeSystem, mostSensitiveFirst)
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Text(
                stringResource(R.string.nav_apps),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
            CollectedContent(state, onRefresh) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(stringResource(R.string.apps_search)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = includeSystem,
                            onClick = { includeSystem = !includeSystem },
                            label = { Text(stringResource(R.string.apps_show_system)) },
                        )
                        FilterChip(
                            selected = mostSensitiveFirst,
                            onClick = { mostSensitiveFirst = !mostSensitiveFirst },
                            label = { Text(stringResource(R.string.apps_sort_sensitive)) },
                        )
                    }
                    Text(
                        stringResource(R.string.apps_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        stringResource(R.string.apps_count, shown.size, all.size),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
        items(shown, key = { it.packageName }) { app ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable { onOpenApp(app.packageName) }
                    .padding(vertical = 12.dp),
            ) {
                Text(app.label, style = MaterialTheme.typography.bodyLarge)
                Text(
                    app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    stringResource(R.string.apps_sensitive_granted, app.grantedSensitiveCount),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            HorizontalDivider()
        }
    }
}

@Composable
fun AppDetailScreen(
    state: CollectorState<List<AppInfo>>,
    packageName: String,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenColumn(R.string.nav_apps) {
        TextButton(onBack) { Text(stringResource(R.string.back)) }
        CollectedContent(state, onRefresh) { apps ->
            val app = apps.firstOrNull { it.packageName == packageName }
            if (app == null) {
                Text(stringResource(R.string.app_not_found))
            } else {
                AppDetails(app)
            }
        }
    }
}

@Composable
private fun AppDetails(app: AppInfo) {
    val dateFormat = DateFormat.getMediumDateFormat(LocalContext.current)
    val date: @Composable (Long) -> String = { dateFormat.format(Date(it)) }
    val (sensitive, other) = app.permissions.partition(AppPermission::isSensitive)
    val (granted, denied) = sensitive.partition(AppPermission::isGranted)

    Text(app.label, style = MaterialTheme.typography.titleLarge)
    PermissionSection(R.string.permissions_sensitive_granted, granted)
    PermissionSection(R.string.permissions_sensitive_denied, denied)
    Section(R.string.section_identity) {
        ReadingRow(R.string.package_name, Reading.Available(app.packageName))
        ReadingRow(R.string.version, app.versionName)
        ReadingRow(R.string.version_code, Reading.Available(app.versionCode))
        ReadingRow(R.string.target_sdk, Reading.Available(app.targetSdk))
        ReadingRow(R.string.system_app, Reading.Available(app.isSystem)) { yesNo(it) }
        ReadingRow(R.string.enabled, Reading.Available(app.isEnabled)) { yesNo(it) }
        ReadingRow(R.string.installed_by, app.installedBy)
        // System images report the epoch, or a fixed date, rather than a real installation.
        if (!app.isSystem) {
            ReadingRow(R.string.first_installed, Reading.Available(app.firstInstalledMillis), date)
            ReadingRow(R.string.last_updated, Reading.Available(app.lastUpdatedMillis), date)
        }
    }
    PermissionSection(R.string.permissions_other, other)
}

@Composable
private fun PermissionSection(@StringRes title: Int, permissions: List<AppPermission>) {
    Section(title) {
        if (permissions.isEmpty()) Text(stringResource(R.string.none))
        permissions.forEach {
            Text(
                it.name.removePrefix("android.permission."),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
