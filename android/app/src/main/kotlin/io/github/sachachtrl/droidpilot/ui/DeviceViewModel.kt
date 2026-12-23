package io.github.sachachtrl.droidpilot.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sachachtrl.droidpilot.collectors.device.DeviceInfo
import io.github.sachachtrl.droidpilot.core.Collector
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.core.Snapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** [result] is null until the first collection finishes. */
data class DeviceUiState(
    val result: Reading<Snapshot<DeviceInfo>>? = null,
    val collecting: Boolean = false,
)

class DeviceViewModel(private val collector: Collector<DeviceInfo>) : ViewModel() {
    private val _state = MutableStateFlow(DeviceUiState())
    val state = _state.asStateFlow()

    private var collection: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        if (collection?.isActive == true) return
        _state.update { it.copy(collecting = true) }
        collection = viewModelScope.launch {
            _state.value = DeviceUiState(result = collector.collect())
        }
    }
}
