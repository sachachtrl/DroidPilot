package io.github.sachachtrl.droidpilot.ui

import android.text.format.DateFormat
import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import io.github.sachachtrl.droidpilot.R
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.core.UnavailableReason
import java.util.Date

@Composable
fun ScreenColumn(@StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

@Composable
fun Section(@StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )
            content()
        }
    }
}

/** Shows progress, the failure, or the collected data together with its collection time. */
@Composable
fun <T> CollectedContent(
    state: CollectorState<T>,
    onRefresh: () -> Unit,
    content: @Composable (T) -> Unit,
) {
    when (val result = state.result) {
        null -> {
            Text(stringResource(R.string.loading))
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        is Reading.Unavailable -> {
            Text(unavailableText(result), color = MaterialTheme.colorScheme.error)
            TextButton(onRefresh, enabled = !state.collecting) {
                Text(stringResource(R.string.refresh))
            }
        }
        is Reading.Available -> {
            val time = DateFormat.getTimeFormat(LocalContext.current)
                .format(Date(result.value.collectedAtMillis))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.collected_at, time),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onRefresh, enabled = !state.collecting) {
                    Text(stringResource(R.string.refresh))
                }
            }
            content(result.value.data)
        }
    }
}

@Composable
fun <T> ReadingRow(
    @StringRes label: Int,
    reading: Reading<T>,
    format: @Composable (T) -> String = { it.toString() },
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when (reading) {
            is Reading.Available -> SelectionContainer {
                Text(
                    format(reading.value),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            is Reading.Unavailable -> Text(
                unavailableText(reading),
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = if (reading.reason == UnavailableReason.ERROR) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

/** One dashboard card. Each collector succeeds or fails on its own. */
@Composable
fun <T> SummarySection(
    @StringRes title: Int,
    state: CollectorState<T>,
    onOpen: () -> Unit,
    content: @Composable (T) -> Unit,
) {
    Section(title) {
        when (val result = state.result) {
            null -> LinearProgressIndicator(Modifier.fillMaxWidth())
            is Reading.Unavailable -> Text(unavailableText(result))
            is Reading.Available -> content(result.value.data)
        }
        TextButton(onOpen) { Text(stringResource(R.string.view_details)) }
    }
}

@Composable
fun yesNo(value: Boolean): String = stringResource(if (value) R.string.yes else R.string.no)

@Composable
fun bytes(value: Long): String = Formatter.formatFileSize(LocalContext.current, value)

@Composable
fun unavailableText(reading: Reading.Unavailable): String {
    val reason = stringResource(
        when (reading.reason) {
            UnavailableReason.NOT_REPORTED -> R.string.reason_not_reported
            UnavailableReason.UNSUPPORTED -> R.string.reason_unsupported
            UnavailableReason.RESTRICTED -> R.string.reason_restricted
            UnavailableReason.ERROR -> R.string.reason_error
        },
    )
    return stringResource(
        R.string.unavailable,
        reading.detail?.let { "$reason ($it)" } ?: reason,
    )
}
