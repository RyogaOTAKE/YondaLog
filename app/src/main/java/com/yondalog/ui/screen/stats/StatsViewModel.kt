package com.yondalog.ui.screen.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yondalog.data.model.BookEntity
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
    val totalFinished: Int = 0,
    val selectedPeriodKey: String? = null,
    val selectedPeriodLabel: String? = null,
    val selectedFinishedBooks: List<BookEntity> = emptyList()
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

    fun selectPeriod(period: String, isMonthly: Boolean) {
        viewModelScope.launch {
            val books = if (isMonthly) {
                repository.getFinishedBooksForMonth(period)
            } else {
                repository.getFinishedBooksForYear(period)
            }
            val label = if (isMonthly) {
                formatYearMonthLabel(period)
            } else {
                if (period.all(Char::isDigit) && period.length == 4) "${period}年" else period
            }
            _uiState.value = _uiState.value.copy(
                selectedPeriodKey = period,
                selectedPeriodLabel = label,
                selectedFinishedBooks = books
            )
        }
    }
}

private fun formatYearMonthLabel(value: String): String {
    if (value.length != 7 || value[4] != '-') return value
    val year = value.substring(0, 4)
    val month = value.substring(5, 7)
    if (!year.all(Char::isDigit) || !month.all(Char::isDigit)) return value
    return "$year/${month}"
}
