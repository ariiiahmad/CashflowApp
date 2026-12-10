package com.example.keuangan.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.keuangan.R
import com.example.keuangan.data.model.TransactionType
import com.example.keuangan.data.model.TransactionWithCategory
import com.example.keuangan.data.repo.NameError
import com.example.keuangan.domain.DayGroup
import com.example.keuangan.domain.Summary
import com.example.keuangan.ui.theme.expenseColor
import com.example.keuangan.ui.theme.incomeColor
import com.example.keuangan.util.CurrencyFormatter
import com.example.keuangan.util.DateFormatter

@StringRes
fun NameError.messageRes(): Int = when (this) {
    NameError.EMPTY -> R.string.error_name_empty
    NameError.DUPLICATE -> R.string.error_name_duplicate
}

@Composable
fun TransactionRow(item: TransactionWithCategory, onClick: () -> Unit) {
    val tx = item.transaction
    val isIncome = tx.type == TransactionType.INCOME
    val note = tx.note?.takeIf { it.isNotBlank() }
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { Text(item.category.name) },
        supportingContent = note?.let { { Text(it, maxLines = 1) } },
        trailingContent = {
            Text(
                text = (if (isIncome) "+" else "-") + CurrencyFormatter.format(tx.amountRupiah),
                color = if (isIncome) incomeColor() else expenseColor(),
                style = MaterialTheme.typography.titleSmall,
            )
        },
    )
}

fun LazyListScope.transactionGroups(groups: List<DayGroup>, onClick: (Long) -> Unit) {
    groups.forEach { group ->
        item(key = "header-${group.date}") {
            Text(
                text = DateFormatter.day(group.date),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        items(group.items, key = { it.transaction.id }) { item ->
            TransactionRow(item) { onClick(item.transaction.id) }
        }
    }
}

@Composable
fun SummaryCard(summary: Summary, closingBalance: Long, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SummaryItem(stringResource(R.string.income), summary.income, incomeColor())
                SummaryItem(stringResource(R.string.expense), summary.expense, expenseColor())
                SummaryItem(
                    stringResource(R.string.balance),
                    summary.balance,
                    if (summary.balance >= 0) incomeColor() else expenseColor(),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.closing_balance), style = MaterialTheme.typography.titleSmall)
                Text(
                    CurrencyFormatter.format(closingBalance),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (closingBalance >= 0) incomeColor() else expenseColor(),
                )
            }
        }
    }
}

@Composable
private fun SummaryItem(label: String, amount: Long, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(
            CurrencyFormatter.format(amount),
            style = MaterialTheme.typography.titleSmall,
            color = color,
        )
    }
}

@Composable
fun PeriodNavigator(
    label: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(R.string.previous))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onNext) {
            Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(R.string.next))
        }
    }
}

@Composable
fun EmptyState(message: String) {
    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun NameDialog(
    title: String,
    initial: String,
    error: NameError?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(MAX_CATEGORY_NAME) },
                label = { Text(stringResource(R.string.category_name)) },
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { e -> { Text(stringResource(e.messageRes())) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

private const val MAX_CATEGORY_NAME = 30
