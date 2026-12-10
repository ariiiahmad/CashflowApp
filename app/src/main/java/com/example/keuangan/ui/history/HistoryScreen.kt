@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.keuangan.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.keuangan.R
import com.example.keuangan.appContainer
import com.example.keuangan.ui.components.EmptyState
import com.example.keuangan.ui.components.SummaryCard
import com.example.keuangan.ui.components.transactionGroups
import com.example.keuangan.ui.theme.expenseColor
import com.example.keuangan.ui.theme.incomeColor
import com.example.keuangan.util.CurrencyFormatter
import com.example.keuangan.util.DateFormatter
import java.time.YearMonth

@Composable
fun HistoryScreen(onMonthClick: (String) -> Unit) {
    val repo = appContainer().transactionRepository
    val viewModel: HistoryViewModel = viewModel(
        factory = viewModelFactory { initializer { HistoryViewModel(repo) } },
    )
    val months by viewModel.months.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(R.string.nav_history)) }) },
    ) { padding ->
        val list = months
        when {
            list == null -> Unit
            list.isEmpty() -> Column(Modifier.padding(padding)) {
                EmptyState(stringResource(R.string.no_history))
            }
            else -> LazyColumn(Modifier.fillMaxSize().padding(padding)) {
                items(list, key = { it.month.toString() }) { item ->
                    val balanceColor =
                        if (item.closingBalance >= 0) incomeColor() else expenseColor()
                    ListItem(
                        modifier = Modifier.clickable { onMonthClick(item.month.toString()) },
                        headlineContent = { Text(DateFormatter.month(item.month)) },
                        supportingContent = {
                            Column {
                                Text(
                                    stringResource(R.string.income) + ": " +
                                        CurrencyFormatter.format(item.summary.income),
                                    color = incomeColor(),
                                )
                                Text(
                                    stringResource(R.string.expense) + ": " +
                                        CurrencyFormatter.format(item.summary.expense),
                                    color = expenseColor(),
                                )
                            }
                        },
                        trailingContent = {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    stringResource(R.string.closing_balance),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                                Text(CurrencyFormatter.format(item.closingBalance), color = balanceColor)
                            }
                        },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
fun MonthDetailScreen(month: String, onBack: () -> Unit, onEdit: (Long) -> Unit) {
    val repo = appContainer().transactionRepository
    val yearMonth = remember(month) { YearMonth.parse(month) }
    val viewModel: MonthDetailViewModel = viewModel(
        key = "month-$month",
        factory = viewModelFactory { initializer { MonthDetailViewModel(repo, yearMonth) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(DateFormatter.month(yearMonth)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item { SummaryCard(state.summary, state.closingBalance, Modifier.padding(16.dp)) }
            if (state.groups.isEmpty()) {
                item { EmptyState(stringResource(R.string.no_transactions)) }
            } else {
                transactionGroups(state.groups, onEdit)
            }
        }
    }
}
