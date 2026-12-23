package tech.sharko.vpn.ui.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tech.sharko.vpn.domain.model.LogLevel
import tech.sharko.vpn.domain.model.LogRecord
import tech.sharko.vpn.domain.port.LogGateway

data class LogUiState(
    val records: List<LogRecord> = emptyList(),
    val level: LogLevel? = null,
    val todayOnly: Boolean = false,
    val now: Long = 0L
) {
    val filtered: List<LogRecord>
        get() {
            val dayStart = now - (now % 86_400_000L)
            return records.filter { record ->
                val levelMatches = level == null || record.level == level
                val dateMatches = !todayOnly || record.timestamp >= dayStart
                levelMatches && dateMatches
            }
        }
}

class LogViewModel(
    private val logGateway: LogGateway,
    private val clock: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val level = MutableStateFlow<LogLevel?>(null)
    private val todayOnly = MutableStateFlow(false)

    val uiState: StateFlow<LogUiState> = combine(
        logGateway.observe(),
        level,
        todayOnly
    ) { records, selectedLevel, dayFilter ->
        LogUiState(
            records = records,
            level = selectedLevel,
            todayOnly = dayFilter,
            now = clock()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LogUiState(now = clock())
    )

    fun setLevel(value: LogLevel?) {
        level.value = value
    }

    fun setTodayOnly(value: Boolean) {
        todayOnly.value = value
    }

    fun clear() {
        viewModelScope.launch { logGateway.clear() }
    }

    suspend fun exportText(): String = logGateway.exportSnapshot()
}
