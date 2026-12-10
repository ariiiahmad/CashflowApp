package com.example.keuangan.data.repo

import androidx.room.withTransaction
import com.example.keuangan.data.db.AppDatabase
import com.example.keuangan.data.db.CategoryDao
import com.example.keuangan.data.db.TransactionDao
import com.example.keuangan.data.model.CategoryEntity
import com.example.keuangan.data.model.TransactionEntity
import com.example.keuangan.data.model.TransactionType
import com.example.keuangan.data.model.TransactionWithCategory
import com.example.keuangan.domain.DateRange
import com.example.keuangan.domain.MonthSummary
import com.example.keuangan.domain.Summary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth

class TransactionRepository(private val dao: TransactionDao) {
    fun observeInRange(range: DateRange): Flow<List<TransactionWithCategory>> =
        dao.observeInRange(range.start, range.end)

    fun observeSummary(range: DateRange): Flow<Summary> =
        dao.observeSummary(range.start, range.end).map { Summary(it.income, it.expense) }

    fun observeBalanceUntil(date: LocalDate): Flow<Long> = dao.observeBalanceUntil(date)

    /** Newest month first; each closing balance accumulates all earlier months. */
    fun observeMonthly(): Flow<List<MonthSummary>> =
        dao.observeMonthlySummaries().map { rows ->
            var running = 0L
            rows.asReversed()
                .map { row ->
                    running += row.income - row.expense
                    MonthSummary(YearMonth.parse(row.month), Summary(row.income, row.expense), running)
                }
                .asReversed()
        }

    suspend fun getById(id: Long): TransactionEntity? = dao.getById(id)

    suspend fun save(transaction: TransactionEntity) {
        if (transaction.id == 0L) dao.insert(transaction) else dao.update(transaction)
    }

    suspend fun delete(id: Long) = dao.deleteById(id)
}

enum class NameError { EMPTY, DUPLICATE }

sealed interface AddCategoryResult {
    data class Success(val id: Long) : AddCategoryResult
    data class Failure(val error: NameError) : AddCategoryResult
}

class CategoryRepository(
    private val db: AppDatabase,
    private val dao: CategoryDao,
    private val transactionDao: TransactionDao,
) {
    fun observeByType(type: TransactionType): Flow<List<CategoryEntity>> = dao.observeByType(type)

    suspend fun add(name: String, type: TransactionType): AddCategoryResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return AddCategoryResult.Failure(NameError.EMPTY)
        if (dao.countByName(trimmed, type, 0) > 0) return AddCategoryResult.Failure(NameError.DUPLICATE)
        return AddCategoryResult.Success(dao.insert(CategoryEntity(name = trimmed, type = type)))
    }

    /** Returns null on success. */
    suspend fun rename(category: CategoryEntity, name: String): NameError? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return NameError.EMPTY
        if (dao.countByName(trimmed, category.type, category.id) > 0) return NameError.DUPLICATE
        dao.update(category.copy(name = trimmed))
        return null
    }

    suspend fun usageCount(categoryId: Long): Int = transactionDao.countByCategory(categoryId)

    suspend fun delete(category: CategoryEntity) = dao.delete(category)

    suspend fun reassignAndDelete(category: CategoryEntity, toId: Long) {
        db.withTransaction {
            transactionDao.reassignCategory(category.id, toId)
            dao.delete(category)
        }
    }
}
