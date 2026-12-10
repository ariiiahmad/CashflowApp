@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.keuangan.ui.categories

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.keuangan.R
import com.example.keuangan.appContainer
import com.example.keuangan.data.model.CategoryEntity
import com.example.keuangan.data.model.TransactionType
import com.example.keuangan.data.repo.NameError
import com.example.keuangan.ui.components.NameDialog

@Composable
fun CategoriesScreen() {
    val repo = appContainer().categoryRepository
    val viewModel: CategoriesViewModel = viewModel(
        factory = viewModelFactory { initializer { CategoriesViewModel(repo) } },
    )
    val type by viewModel.type.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val pendingDelete by viewModel.pendingDelete.collectAsStateWithLifecycle()

    var showAdd by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CategoryEntity?>(null) }
    var nameError by remember { mutableStateOf<NameError?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(R.string.nav_categories)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                nameError = null
                showAdd = true
            }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_category))
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = if (type == TransactionType.EXPENSE) 0 else 1) {
                Tab(
                    selected = type == TransactionType.EXPENSE,
                    onClick = { viewModel.setType(TransactionType.EXPENSE) },
                    text = { Text(stringResource(R.string.expense)) },
                )
                Tab(
                    selected = type == TransactionType.INCOME,
                    onClick = { viewModel.setType(TransactionType.INCOME) },
                    text = { Text(stringResource(R.string.income)) },
                )
            }
            LazyColumn(Modifier.fillMaxSize()) {
                items(categories, key = { it.id }) { category ->
                    ListItem(
                        headlineContent = { Text(category.name) },
                        trailingContent = {
                            Row {
                                IconButton(onClick = {
                                    nameError = null
                                    renameTarget = category
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.edit))
                                }
                                if (!category.isDefault) {
                                    IconButton(onClick = { viewModel.requestDelete(category) }) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = stringResource(R.string.delete),
                                        )
                                    }
                                }
                            }
                        },
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    if (showAdd) {
        NameDialog(
            title = stringResource(R.string.add_category),
            initial = "",
            error = nameError,
            onDismiss = { showAdd = false },
            onConfirm = { name ->
                viewModel.add(name) { error ->
                    nameError = error
                    if (error == null) showAdd = false
                }
            },
        )
    }

    renameTarget?.let { target ->
        NameDialog(
            title = stringResource(R.string.rename_category),
            initial = target.name,
            error = nameError,
            onDismiss = { renameTarget = null },
            onConfirm = { name ->
                viewModel.rename(target, name) { error ->
                    nameError = error
                    if (error == null) renameTarget = null
                }
            },
        )
    }

    pendingDelete?.let { category ->
        val replacements = categories.filter { it.id != category.id }
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            title = { Text(stringResource(R.string.reassign_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.reassign_message, category.name))
                    if (replacements.isEmpty()) {
                        Text(
                            stringResource(R.string.no_replacement),
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    } else {
                        LazyColumn(Modifier.padding(top = 8.dp)) {
                            items(replacements, key = { it.id }) { option ->
                                ListItem(
                                    modifier = Modifier.clickable { viewModel.confirmReassign(option.id) },
                                    headlineContent = { Text(option.name) },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
