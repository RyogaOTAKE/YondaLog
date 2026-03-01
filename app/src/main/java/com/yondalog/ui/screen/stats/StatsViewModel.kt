package com.yondalog.ui.screen.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yondalog.data.model.MonthlyBookCount
import com.yondalog.domain.ReadingLogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StatsUiState(
    val monthlyData: List<MonthlyBookCount> = emptyList(),
    val yearlyData: List<MonthlyBookCount> = emptyList(),
    val totalFinished: Int = 0
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val repository: ReadingLogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StatsUiState())
    val uiState: StateFlow<StatsUiState> = _uiState

    init {
        viewModelScope.launch {
            val data = repository.getFinishedBooksByMonth()
            val yearlyData = data
                .groupBy { it.month.take(4) }
                .map { (year, items) -> MonthlyBookCount(year, items.sumOf { it.count }) }
                .sortedBy { it.month }
            _uiState.value = StatsUiState(
                monthlyData = data,
                yearlyData = yearlyData,
                totalFinished = data.sumOf { it.count }
            )
        }
    }
}
