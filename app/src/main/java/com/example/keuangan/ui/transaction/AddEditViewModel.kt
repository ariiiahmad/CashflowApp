package com.example.keuangan.ui.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.keuangan.data.model.CategoryEntity
import com.example.keuangan.data.model.TransactionEntity
import com.example.keuangan.data.model.TransactionType
import com.example.keuangan.data.repo.AddCategoryResult
import com.example.keuangan.data.repo.CategoryRepository
import com.example.keuangan.data.repo.NameError
import com.example.keuangan.data.repo.TransactionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

const val MAX_AMOUNT_DIGITS = 12

data class TransactionForm(
    val type: TransactionType = TransactionType.EXPENSE,
    /** Digits only, no separators. */
    val amountDigits: String = "",
    val categoryId: Long? = null,
    val date: LocalDate = LocalDate.now(),
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

data class AddEditUiState(
    val form: TransactionForm = TransactionForm(),
    val categories: List<CategoryEntity> = emptyList(),
    /** Chosen category, falling back to the first category of the current type. */
    val selectedCategoryId: Long? = null,
    val finished: Boolean = false,
) {
    val canSave: Boolean
        get() = (form.amountDigits.toLongOrNull() ?: 0L) > 0L && selectedCategoryId != null
}

class AddEditViewModel(
    private val transactions: TransactionRepository,
    private val categoriesRepo: CategoryRepository,
    private val editId: Long?,
) : ViewModel() {
    private val form = MutableStateFlow(TransactionForm())
    private val finished = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val categories = form.map { it.type }
        .distinctUntilChanged()
        .flatMapLatest { categoriesRepo.observeByType(it) }

    val state: StateFlow<AddEditUiState> = combine(form, categories, finished) { f, c, done ->
        val selected = f.categoryId?.takeIf { id -> c.any { it.id == id } } ?: c.firstOrNull()?.id
        AddEditUiState(f, c, selected, done)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AddEditUiState())

    init {
        if (editId != null) {
            viewModelScope.launch {
                transactions.getById(editId)?.let { tx ->
                    form.value = TransactionForm(
                        type = tx.type,
                        amountDigits = tx.amountRupiah.toString(),
                        categoryId = tx.categoryId,
                        date = tx.date,
                        note = tx.note.orEmpty(),
                        createdAt = tx.createdAt,
                    )
                }
            }
        }
    }

    fun setType(type: TransactionType) = form.update {
        if (it.type == type) it else it.copy(type = type, categoryId = null)
    }

    fun setAmount(input: String) = form.update {
        it.copy(amountDigits = input.filter(Char::isDigit).take(MAX_AMOUNT_DIGITS))
    }

    fun setCategory(id: Long) = form.update { it.copy(categoryId = id) }

    fun setDate(date: LocalDate) = form.update { it.copy(date = date) }

    fun setNote(note: String) = form.update { it.copy(note = note) }

    /** [onResult] gets null on success, or the validation error. */
    fun addCategory(name: String, onResult: (NameError?) -> Unit) {
        viewModelScope.launch {
            when (val result = categoriesRepo.add(name, form.value.type)) {
                is AddCategoryResult.Success -> {
                    setCategory(result.id)
                    onResult(null)
                }
                is AddCategoryResult.Failure -> onResult(result.error)
            }
        }
    }

    fun save() {
        val s = state.value
        val amount = s.form.amountDigits.toLongOrNull() ?: return
        val categoryId = s.selectedCategoryId ?: return
        if (amount <= 0 || s.finished) return
        viewModelScope.launch {
            transactions.save(
                TransactionEntity(
                    id = editId ?: 0L,
                    type = s.form.type,
                    amountRupiah = amount,
                    categoryId = categoryId,
                    date = s.form.date,
                    note = s.form.note.trim().ifEmpty { null },
                    createdAt = s.form.createdAt,
                ),
            )
            finished.value = true
        }
    }

    fun delete() {
        val id = editId ?: return
        viewModelScope.launch {
            transactions.delete(id)
            finished.value = true
        }
    }
}
