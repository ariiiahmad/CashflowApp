package com.example.keuangan.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.keuangan.data.model.CategoryEntity
import com.example.keuangan.data.model.TransactionType
import com.example.keuangan.data.repo.AddCategoryResult
import com.example.keuangan.data.repo.CategoryRepository
import com.example.keuangan.data.repo.NameError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CategoriesViewModel(private val repository: CategoryRepository) : ViewModel() {
    private val _type = MutableStateFlow(TransactionType.EXPENSE)
    val type: StateFlow<TransactionType> = _type.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val categories: StateFlow<List<CategoryEntity>> = _type
        .flatMapLatest { repository.observeByType(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Category that is in use and waits for the user to pick a replacement. */
    private val _pendingDelete = MutableStateFlow<CategoryEntity?>(null)
    val pendingDelete: StateFlow<CategoryEntity?> = _pendingDelete.asStateFlow()

    fun setType(type: TransactionType) {
        _type.value = type
    }

    /** [onResult] gets null on success, or the validation error. */
    fun add(name: String, onResult: (NameError?) -> Unit) {
        viewModelScope.launch {
            when (val result = repository.add(name, _type.value)) {
                is AddCategoryResult.Success -> onResult(null)
                is AddCategoryResult.Failure -> onResult(result.error)
            }
        }
    }

    fun rename(category: CategoryEntity, name: String, onResult: (NameError?) -> Unit) {
        viewModelScope.launch { onResult(repository.rename(category, name)) }
    }

    fun requestDelete(category: CategoryEntity) {
        if (category.isDefault) return
        viewModelScope.launch {
            if (repository.usageCount(category.id) == 0) {
                repository.delete(category)
            } else {
                _pendingDelete.value = category
            }
        }
    }

    fun confirmReassign(replacementId: Long) {
        val category = _pendingDelete.value ?: return
        viewModelScope.launch {
            repository.reassignAndDelete(category, replacementId)
            _pendingDelete.value = null
        }
    }

    fun cancelDelete() {
        _pendingDelete.value = null
    }
}
