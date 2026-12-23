package io.github.sachachtrl.droidpilot.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sachachtrl.droidpilot.report.Report
import io.github.sachachtrl.droidpilot.report.ReportExporter
import io.github.sachachtrl.droidpilot.report.ReportPart
import java.io.IOException
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReportUiState(
    /** Addresses and crash messages can identify the user, so they are left out by default. */
    val parts: Set<ReportPart> =
        setOf(
            ReportPart.DEVICE,
            ReportPart.SECURITY,
            ReportPart.APPS,
            ReportPart.BATTERY,
            ReportPart.NETWORK,
        ),
    val preparing: Boolean = false,
    val report: Report? = null,
    val saveResult: SaveResult? = null,
)

enum class SaveResult { SAVED, FAILED }

class ReportViewModel(private val exporter: ReportExporter) : ViewModel() {
    private val _state = MutableStateFlow(ReportUiState())
    val state = _state.asStateFlow()

    /** Drops the prepared report, so what is saved always matches the current choice. */
    fun toggle(part: ReportPart) = _state.update {
        ReportUiState(parts = if (part in it.parts) it.parts - part else it.parts + part)
    }

    fun prepare() {
        val parts = _state.value.parts
        if (_state.value.preparing) return
        _state.value = ReportUiState(parts, preparing = true)
        viewModelScope.launch {
            val report = exporter.export(parts)
            // The choice may have changed during the collection.
            _state.update { if (it.parts == parts) it.copy(preparing = false, report = report) else it }
        }
    }

    /** Saves exactly the text that was previewed. */
    fun save(open: () -> OutputStream?) {
        val json = _state.value.report?.json
        viewModelScope.launch {
            val saved = json != null && withContext(Dispatchers.IO) { write(json, open) }
            _state.update { it.copy(saveResult = if (saved) SaveResult.SAVED else SaveResult.FAILED) }
        }
    }

    private fun write(json: String, open: () -> OutputStream?): Boolean = try {
        val stream = open()
        stream?.use { it.write(json.toByteArray()) }
        stream != null
    } catch (_: IOException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
