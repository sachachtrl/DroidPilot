package io.github.sachachtrl.droidpilot.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.sachachtrl.droidpilot.R
import io.github.sachachtrl.droidpilot.report.ReportPart
import java.io.OutputStream

@Composable
fun ReportScreen(
    state: ReportUiState,
    extendedAccess: Boolean,
    onToggle: (ReportPart) -> Unit,
    onPrepare: () -> Unit,
    onSave: (open: () -> OutputStream?) -> Unit,
) {
    val resolver = LocalContext.current.contentResolver
    val picker = rememberLauncherForActivityResult(CreateDocument("application/json")) { uri ->
        if (uri != null) onSave { resolver.openOutputStream(uri, "wt") }
    }
    val report = state.report
    val lines = remember(report) { report?.json?.lines().orEmpty() }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.nav_report),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(R.string.report_explanation))
                Column {
                    ReportPart.entries
                        .filter { extendedAccess || !it.needsExtendedAccess }
                        .forEach { part -> PartRow(part, part in state.parts) { onToggle(part) } }
                }
                Button(onPrepare, enabled = !state.preparing && state.parts.isNotEmpty()) {
                    Text(stringResource(R.string.report_prepare))
                }
                if (state.preparing) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (report != null) {
                    Button({ picker.launch(report.fileName) }) {
                        Text(stringResource(R.string.report_save))
                    }
                }
                when (state.saveResult) {
                    SaveResult.SAVED -> Text(stringResource(R.string.report_saved))
                    SaveResult.FAILED -> Text(
                        stringResource(R.string.report_failed),
                        color = MaterialTheme.colorScheme.error,
                    )
                    null -> Unit
                }
                if (report != null) {
                    Text(
                        stringResource(R.string.report_preview),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                }
            }
        }
        items(lines) {
            Text(it, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun PartRow(part: ReportPart, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(checked, role = Role.Checkbox, onValueChange = { onToggle() }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked, onCheckedChange = null, modifier = Modifier.padding(12.dp))
        Text(stringResource(part.label), Modifier.weight(1f))
    }
}

private val ReportPart.needsExtendedAccess: Boolean
    get() = this == ReportPart.BATTERY_USAGE || this == ReportPart.CRASHES

@get:StringRes
private val ReportPart.label: Int
    get() = when (this) {
        ReportPart.DEVICE -> R.string.nav_device
        ReportPart.SECURITY -> R.string.report_security
        ReportPart.APPS -> R.string.report_apps
        ReportPart.BATTERY -> R.string.nav_battery
        ReportPart.NETWORK -> R.string.nav_network
        ReportPart.NETWORK_ADDRESSES -> R.string.report_addresses
        ReportPart.BATTERY_USAGE -> R.string.consumption_per_app
        ReportPart.CRASHES -> R.string.report_crashes
    }
