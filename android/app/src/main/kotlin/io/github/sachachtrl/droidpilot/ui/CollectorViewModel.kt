package io.github.sachachtrl.droidpilot.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sachachtrl.droidpilot.core.Collector
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.core.Snapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** [result] is null until the first collection finishes. */
data class CollectorState<out T>(
    val result: Reading<Snapshot<T>>? = null,
    val collecting: Boolean = false,
)

class CollectorViewModel<T>(private val collector: Collector<T>) : ViewModel() {
    private val _state = MutableStateFlow(CollectorState<T>())
    val state = _state.asStateFlow()

    private var collection: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        if (collection?.isActive == true) return
        _state.update { it.copy(collecting = true) }
        collection = viewModelScope.launch {
            _state.value = CollectorState(result = collector.collect())
        }
    }
}
