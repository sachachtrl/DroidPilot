package io.github.sachachtrl.droidpilot.ui

import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.sachachtrl.droidpilot.R
import io.github.sachachtrl.droidpilot.integrations.shizuku.Crash
import io.github.sachachtrl.droidpilot.integrations.shizuku.CrashKind
import io.github.sachachtrl.droidpilot.integrations.shizuku.ShizukuState

@Composable
fun ExtendedAccessScreen(state: ShizukuState, onRefresh: () -> Unit, onRequest: () -> Unit) {
    ScreenColumn(R.string.nav_extended) {
        Section(R.string.status) {
            Text(stringResource(state.label), color = MaterialTheme.colorScheme.onSurface)
            if (state == ShizukuState.PERMISSION_REQUIRED) {
                Button(onRequest) { Text(stringResource(R.string.extended_allow)) }
            }
            TextButton(onRefresh) { Text(stringResource(R.string.refresh)) }
        }
        Section(R.string.extended_adds_title) { Text(stringResource(R.string.extended_adds)) }
        Section(R.string.extended_risk_title) { Text(stringResource(R.string.extended_risk)) }
    }
}

@Composable
fun CrashesScreen(
    /** Null while extended access is not ready. */
    state: CollectorState<List<Crash>>?,
    onRefresh: () -> Unit,
    onOpenExtendedAccess: () -> Unit,
) {
    ScreenColumn(R.string.nav_crashes) {
        if (state == null) {
            ExtendedAccessNeeded(onOpenExtendedAccess)
            return@ScreenColumn
        }
        Text(stringResource(R.string.crashes_explanation))
        CollectedContent(state, onRefresh) { crashes ->
            if (crashes.isEmpty()) Text(stringResource(R.string.crashes_none))
            crashes.forEach { CrashItem(it) }
        }
    }
}

@Composable
private fun CrashItem(crash: Crash) {
    val time = DateUtils.formatDateTime(
        LocalContext.current,
        crash.timeMillis,
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME,
    )
    val kind = stringResource(
        when (crash.kind) {
            CrashKind.JAVA -> R.string.crash_java
            CrashKind.NATIVE -> R.string.crash_native
        },
    )
    Text(
        crash.process ?: stringResource(R.string.crash_unknown_process),
        style = MaterialTheme.typography.titleSmall,
    )
    Text("$time · $kind", style = MaterialTheme.typography.bodySmall)
    Text(crash.summary, style = MaterialTheme.typography.bodyMedium)
}

@Composable
fun ExtendedAccessNeeded(onOpen: () -> Unit) {
    Text(stringResource(R.string.extended_needed))
    TextButton(onOpen) { Text(stringResource(R.string.nav_extended)) }
}

@get:StringRes
val ShizukuState.label: Int
    get() = when (this) {
        ShizukuState.NOT_INSTALLED -> R.string.shizuku_not_installed
        ShizukuState.NOT_RUNNING -> R.string.shizuku_not_running
        ShizukuState.UNSUPPORTED_VERSION -> R.string.shizuku_unsupported
        ShizukuState.PERMISSION_REQUIRED -> R.string.shizuku_permission_required
        ShizukuState.PERMISSION_DENIED -> R.string.shizuku_permission_denied
        ShizukuState.READY -> R.string.shizuku_ready
    }
