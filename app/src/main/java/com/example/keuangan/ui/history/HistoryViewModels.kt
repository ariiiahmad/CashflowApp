package com.example.keuangan.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.keuangan.data.repo.TransactionRepository
import com.example.keuangan.domain.DayGroup
import com.example.keuangan.domain.MonthSummary
import com.example.keuangan.domain.Summary
import com.example.keuangan.domain.groupByDate
import com.example.keuangan.domain.toDateRange
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

class HistoryViewModel(repository: TransactionRepository) : ViewModel() {
    /** null while loading. */
    val months: StateFlow<List<MonthSummary>?> = repository.observeMonthly()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

data class MonthDetailUiState(
    val summary: Summary = Summary(0, 0),
    val closingBalance: Long = 0,
    val groups: List<DayGroup> = emptyList(),
)

class MonthDetailViewModel(repository: TransactionRepository, month: YearMonth) : ViewModel() {
    private val range = month.toDateRange()

    val state: StateFlow<MonthDetailUiState> = combine(
        repository.observeInRange(range),
        repository.observeSummary(range),
        repository.observeBalanceUntil(range.end),
    ) { transactions, summary, closing ->
        MonthDetailUiState(summary, closing, transactions.groupByDate())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MonthDetailUiState())
}
