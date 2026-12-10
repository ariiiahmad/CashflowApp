@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.keuangan.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.keuangan.R
import com.example.keuangan.appContainer
import com.example.keuangan.domain.Period
import com.example.keuangan.ui.components.EmptyState
import com.example.keuangan.ui.components.PeriodNavigator
import com.example.keuangan.ui.components.SummaryCard
import com.example.keuangan.ui.components.transactionGroups
import com.example.keuangan.util.DateFormatter

@Composable
fun HomeScreen(onAdd: () -> Unit, onEdit: (Long) -> Unit) {
    val repo = appContainer().transactionRepository
    val viewModel: HomeViewModel = viewModel(
        factory = viewModelFactory { initializer { HomeViewModel(repo) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            CenterAlignedTopAppBar(title = { Text(stringResource(R.string.nav_home)) })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_transaction))
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 88.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Period.entries.forEach { period ->
                        FilterChip(
                            selected = state.period == period,
                            onClick = { viewModel.setPeriod(period) },
                            label = { Text(stringResource(period.labelRes())) },
                        )
                    }
                }
            }
            item {
                PeriodNavigator(
                    label = DateFormatter.periodLabel(state.period, state.anchor),
                    onPrevious = viewModel::previous,
                    onNext = viewModel::next,
                )
            }
            item {
                SummaryCard(state.summary, state.closingBalance, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
            if (state.groups.isEmpty()) {
                item { EmptyState(stringResource(R.string.no_transactions)) }
            } else {
                transactionGroups(state.groups, onEdit)
            }
        }
    }
}

private fun Period.labelRes(): Int = when (this) {
    Period.DAY -> R.string.period_day
    Period.WEEK -> R.string.period_week
    Period.MONTH -> R.string.period_month
}
