package com.example.keuangan.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.keuangan.data.repo.TransactionRepository
import com.example.keuangan.domain.DayGroup
import com.example.keuangan.domain.Period
import com.example.keuangan.domain.Summary
import com.example.keuangan.domain.groupByDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class HomeUiState(
    val period: Period = Period.DAY,
    val anchor: LocalDate = LocalDate.now(),
    val summary: Summary = Summary(0, 0),
    val closingBalance: Long = 0,
    val groups: List<DayGroup> = emptyList(),
)

class HomeViewModel(private val repository: TransactionRepository) : ViewModel() {
    private val period = MutableStateFlow(Period.DAY)
    private val anchor = MutableStateFlow(LocalDate.now())

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<HomeUiState> = combine(period, anchor) { p, a -> p to a }
        .flatMapLatest { (p, a) ->
            val range = p.range(a)
            combine(
                repository.observeInRange(range),
                repository.observeSummary(range),
                repository.observeBalanceUntil(range.end),
            ) { transactions, summary, closing ->
                HomeUiState(p, a, summary, closing, transactions.groupByDate())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun setPeriod(value: Period) {
        period.value = value
    }

    fun previous() {
        anchor.value = period.value.shift(anchor.value, -1)
    }

    fun next() {
        anchor.value = period.value.shift(anchor.value, 1)
    }
}
